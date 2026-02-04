package com.aryan.ecom.repository;

import java.util.List;
import java.util.Optional;

import com.aryan.ecom.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.aryan.ecom.model.CartItems;
@Repository
public interface CartItemsRepository extends JpaRepository<CartItems, Long> {

	List<CartItems> findByOrderId(Long orderId);

	Optional<CartItems> findByProductIdAndOrderIdAndUserId(Long productId, Long orderId, Long userId);

	List<CartItems> findByUserIdAndOrderId(Long userId, Long orderId);
}

