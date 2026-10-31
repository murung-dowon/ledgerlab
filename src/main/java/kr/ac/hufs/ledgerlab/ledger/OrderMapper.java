package kr.ac.hufs.ledgerlab.ledger;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderMapper {

	/** 주문 등록. 실행 후 order.getOrderId()에 생성된 ID가 채워집니다. */
	int insert(Order order);

	Order findById(long orderId);

}
