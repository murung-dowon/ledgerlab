package kr.ac.hufs.ledgerlab.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import kr.ac.hufs.ledgerlab.batch.AdjustService;
import kr.ac.hufs.ledgerlab.batch.CloseMapper;
import kr.ac.hufs.ledgerlab.batch.CloseResult;
import kr.ac.hufs.ledgerlab.batch.CloseService;
import kr.ac.hufs.ledgerlab.batch.FaultInjectionService;
import kr.ac.hufs.ledgerlab.batch.ReconMapper;
import kr.ac.hufs.ledgerlab.batch.ReconResult;
import kr.ac.hufs.ledgerlab.batch.ReconService;
import kr.ac.hufs.ledgerlab.batch.ReconSummary;
import kr.ac.hufs.ledgerlab.batch.ReconTrace;
import kr.ac.hufs.ledgerlab.integrity.IntegrityService;
import kr.ac.hufs.ledgerlab.ledger.Account;
import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.PriceService;

/**
 * 운영자 화면: 대시보드(마감·검산 버튼), 검산 결과·불일치 상세. /admin/**은 LoginInterceptor가 ADMIN만 통과시킵니다.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

	private final CloseService closeService;
	private final ReconService reconService;
	private final FaultInjectionService faultInjectionService;
	private final CloseMapper closeMapper;
	private final ReconMapper reconMapper;
	private final AccountMapper accountMapper;
	private final BusinessDateService businessDateService;
	private final PriceService priceService;
	private final AdjustService adjustService;
	private final IntegrityService integrityService;

	public AdminController(CloseService closeService, ReconService reconService,
			FaultInjectionService faultInjectionService, CloseMapper closeMapper, ReconMapper reconMapper,
			AccountMapper accountMapper, BusinessDateService businessDateService,
			PriceService priceService, AdjustService adjustService, IntegrityService integrityService) {
		this.closeService = closeService;
		this.reconService = reconService;
		this.faultInjectionService = faultInjectionService;
		this.closeMapper = closeMapper;
		this.reconMapper = reconMapper;
		this.accountMapper = accountMapper;
		this.businessDateService = businessDateService;
		this.priceService = priceService;
		this.adjustService = adjustService;
		this.integrityService = integrityService;
	}

	/** 대시보드: 현재 영업일, 마지막 마감일, 계좌 수, 최근 검산 결과, 마감·검산 이력 */
	@GetMapping
	public String dashboard(Model model) {
		model.addAttribute("businessDate", businessDateService.current());
		model.addAttribute("lastClosedDate", businessDateService.lastClosed());
		model.addAttribute("accountCount", accountMapper.count());
		model.addAttribute("lastRecon", reconMapper.findLatestSummary(null));
		model.addAttribute("closes", closeMapper.findRecentCloses(5));
		model.addAttribute("recons", reconMapper.findRecentSummaries(5));
		model.addAttribute("faultInjection", faultInjectionService.isEnabled());
		return "admin/dashboard";
	}

	/** 종목 가격 갱신. 영업일마다 한 번만 바뀝니다. */
	@PostMapping("/prices")
	public String refreshPrices(RedirectAttributes ra) {
		try {
			ra.addFlashAttribute("message", String.format("종목 가격을 %s 기준으로 갱신했습니다.", priceService.refresh()));
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
		}
		return "redirect:/admin";
	}

	/** 일마감. businessDate는 화면에 표시된 영업일로, 버튼을 두 번 눌러 이틀이 마감되는 것을 막습니다. */
	@PostMapping("/close")
	public String close(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessDate,
			RedirectAttributes ra) {
		try {
			CloseResult result = closeService.close(businessDate);
			ra.addFlashAttribute("message", String.format("%s 마감 완료 · 확정 잔고 %d행 저장 · 다음 영업일 %s",
					result.closedDate(), result.snapshotRows(), result.nextBusinessDate()));
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
		}
		return "redirect:/admin";
	}

	/** 검산 실행. businessDate를 생략하면 마지막 마감일을 검산하고 결과 화면으로 이동합니다. */
	@PostMapping("/recon")
	public String recon(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessDate,
			RedirectAttributes ra) {
		ReconSummary summary;
		try {
			summary = reconService.run(businessDate);
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
			return "redirect:/admin";
		}
		ra.addAttribute("date", summary.getBusinessDate().toString());
		return "redirect:/admin/recon";
	}

	/** 검산 결과: 해당 영업일의 가장 최근 실행. 기본은 불일치만, all=true면 전체 */
	@GetMapping("/recon")
	public String reconResult(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(defaultValue = "false") boolean all, Model model) {
		ReconSummary summary = reconMapper.findLatestSummary(date);
		List<ReconResult> results = summary == null ? List.of() : reconMapper.findResults(summary.getRunAt(), !all);
		model.addAttribute("summary", summary);
		model.addAttribute("results", results);
		model.addAttribute("all", all);
		return "admin/recon";
	}

	/** 원인 추적: 불일치 계좌·자산을 마감일별로 다시 맞춰 보고, 처음 어긋난 날의 원장 기록을 보여 줍니다. */
	@GetMapping("/recon/trace")
	public String reconTrace(@RequestParam String accountNo, @RequestParam String asset, Model model,
							 RedirectAttributes ra) {
		Account account = accountMapper.findByAccountNo(accountNo);
		if (account == null || !adjustService.isValidAsset(asset)) {
			ra.addFlashAttribute("error", ErrorCode.INVALID_INPUT.name());
			return "redirect:/admin";
		}
		List<ReconTrace> traces = reconMapper.findDailyTrace(account.getAccountId(), asset);
		ReconTrace firstBreak = ReconTrace.findOpenBreak(traces);

		model.addAttribute("account", account);
		model.addAttribute("asset", asset);
		model.addAttribute("traces", traces);
		model.addAttribute("firstBreak", firstBreak);
		model.addAttribute("currentGap", adjustService.currentGap(account, asset));
		model.addAttribute("entries", firstBreak == null ? List.of()
				: reconMapper.findDayEntries(account.getAccountId(), asset, firstBreak.getBusinessDate()));
		return "admin/recon-trace";
	}

	/** 보정 전표 등록. amount는 화면에 표시된 차이로, 그사이 값이 바뀌었으면 거절합니다. */
	@PostMapping("/adjust")
	public String adjust(@RequestParam String accountNo, @RequestParam String asset, @RequestParam long amount,
			@RequestParam String memo, RedirectAttributes ra) {
		try {
			long txId = adjustService.adjust(accountNo, asset, amount, memo);
			ra.addFlashAttribute("message", String.format("보정 전표 #%d를 등록했습니다. 다음 마감 후 검산부터 일치합니다.", txId));
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
		}
		ra.addAttribute("accountNo", accountNo);
		ra.addAttribute("asset", asset);
		return "redirect:/admin/recon/trace";
	}

	/** 원장 무결성 검증: 해시 체인을 처음부터 다시 계산하고 마감 앵커와 대조합니다. 조회만 합니다. */
	@GetMapping("/integrity")
	public String integrity(Model model) {
		model.addAttribute("report", integrityService.verify());
		model.addAttribute("anchorFile", integrityService.anchorFile());
		return "admin/integrity";
	}

	/** 시연용 장애 주입: 원장 없이 예수금만 바꿉니다. */
	@PostMapping("/demo/fault")
	public String fault(@RequestParam String accountNo, @RequestParam long amount, RedirectAttributes ra) {
		try {
			faultInjectionService.corruptCash(accountNo, amount);
			ra.addFlashAttribute("message", String.format("장애 주입: %s 예수금 %+,d원 (원장 기록 없음). 마감 → 검산으로 확인하세요.",
					accountNo, amount));
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
		}
		return "redirect:/admin";
	}

}
