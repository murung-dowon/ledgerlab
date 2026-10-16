package kr.ac.hufs.ledgerlab.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import kr.ac.hufs.ledgerlab.ledger.StockMapper;

/**
 * 개발환경 확인용 첫 화면. DB 연결 → MyBatis → Thymeleaf 흐름이 동작하면 종목 10개가 표시됩니다.
 */
@Controller
public class HomeController {

	private final StockMapper stockMapper;

	public HomeController(StockMapper stockMapper) {
		this.stockMapper = stockMapper;
	}

	@GetMapping("/")
	public String home(Model model) {
		model.addAttribute("stocks", stockMapper.findAll());
		return "index";
	}

}
