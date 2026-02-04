package com.aryan.ecom.services.customer.cart;

import java.util.*;
import java.util.stream.Collectors;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.aryan.ecom.dto.AddProductInCartDto;
import com.aryan.ecom.dto.CartItemsDto;
import com.aryan.ecom.dto.OrderDto;
import com.aryan.ecom.dto.PlaceOrderDto;
import com.aryan.ecom.enums.OrderStatus;
import com.aryan.ecom.exceptions.ValidationException;
import com.aryan.ecom.model.CartItems;
import com.aryan.ecom.model.Coupon;
import com.aryan.ecom.model.Order;
import com.aryan.ecom.model.Product;
import com.aryan.ecom.model.User;
import com.aryan.ecom.repository.CartItemsRepository;
import com.aryan.ecom.repository.CouponRepository;
import com.aryan.ecom.repository.OrderRepository;
import com.aryan.ecom.repository.ProductRepository;
import com.aryan.ecom.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {

	@Autowired
	private final OrderRepository orderRepository;

	@Autowired
	private final UserRepository userRepository;

	@Autowired
	private final CartItemsRepository cartItemsRepository;

	@Autowired
	private final ProductRepository productRepository;

	@Autowired
	private final CouponRepository couponRepository;

	@Override
	@Transactional
	public ResponseEntity<CartItemsDto> addProductToCart(AddProductInCartDto addProductInCartDto) {
		// 1. Fetch product and user
		Product product = productRepository.findById(addProductInCartDto.getProductId())
				.orElseThrow(() -> new ValidationException("Product not found"));

		User user = userRepository.findById(addProductInCartDto.getUserId())
				.orElseThrow(() -> new ValidationException("User not found"));

		// 2. Find or create active pending order
		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(user.getId(), OrderStatus.Pending);
		if (activeOrder == null) {
			activeOrder = new Order();
			activeOrder.setUser(user);
			activeOrder.setAmount(0L);
			activeOrder.setTotalAmount(0L);
			activeOrder.setDiscount(0L);
			activeOrder.setOrderStatus(OrderStatus.Pending);
			activeOrder = orderRepository.save(activeOrder);
		}

		// 3. Look for existing cart item
		Optional<CartItems> optionalCartItem = cartItemsRepository
				.findByProductIdAndOrderIdAndUserId(product.getId(), activeOrder.getId(), user.getId());

		CartItems cartItem;
		if (optionalCartItem.isPresent()) {
			// Item exists, increment quantity
			cartItem = optionalCartItem.get();
			cartItem.setQuantity(cartItem.getQuantity() + 1);
		} else {
			// Item does not exist, create new
			cartItem = new CartItems();
			cartItem.setProduct(product);
			cartItem.setUser(user);
			cartItem.setOrder(activeOrder);
			cartItem.setPrice(product.getPrice());
			cartItem.setQuantity(1L);
		}

		// 4. Save (new or updated) safely
		CartItems savedCartItem = cartItemsRepository.saveAndFlush(cartItem); // <-- saveAndFlush pour forcer l'insert/update immédiatement

		// 5. Recalculate order totals
		long total = cartItemsRepository.findByOrderId(activeOrder.getId())
				.stream()
				.mapToLong(ci -> (ci.getPrice() != null ? ci.getPrice() : 0) *
						(ci.getQuantity() != null ? ci.getQuantity() : 0))
				.sum();

		activeOrder.setTotalAmount(total);
		activeOrder.setAmount(total);
		orderRepository.save(activeOrder);

		return ResponseEntity.status(HttpStatus.CREATED).body(savedCartItem.getCartDto());
	}

	public OrderDto getCartByUserId(Long userId) {
		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(userId, OrderStatus.Pending);
		// if order is in other state than pending
		if (activeOrder == null)
			return null;
		List<CartItemsDto> cartItemsDtosList = activeOrder.getCartItems().stream().map(CartItems::getCartDto)
				.collect(Collectors.toList());

		OrderDto orderDto = new OrderDto();
		orderDto.setId(activeOrder.getId());
		orderDto.setAmount(activeOrder.getAmount());
		orderDto.setOrderStatus(activeOrder.getOrderStatus());
		orderDto.setDiscount(activeOrder.getDiscount());
		orderDto.setTotalAmount(activeOrder.getTotalAmount());
		orderDto.setCartItems(cartItemsDtosList);
		if (activeOrder.getCoupon() != null)
			orderDto.setCouponCode(activeOrder.getCoupon().getCode());

		if (activeOrder.getCoupon() != null) {
			orderDto.setCouponName(activeOrder.getCoupon().getName());
		}

		return orderDto;
	}

	public OrderDto applyCoupon(Long userId, String code) {
		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(userId, OrderStatus.Pending);
		Coupon coupon = couponRepository.findByCode(code)
				.orElseThrow(() -> new ValidationException("coupon not found"));
		if (couponIsExpired(coupon)) {
			throw new ValidationException("coupon is expired");
		}
		double discountAmount = ((coupon.getDiscount() / 100.0) * activeOrder.getTotalAmount());
		double netAmount = activeOrder.getTotalAmount() - discountAmount;

		activeOrder.setAmount((long) netAmount);
		activeOrder.setDiscount((long) discountAmount);
		activeOrder.setCoupon(coupon);

		orderRepository.save(activeOrder);
		return activeOrder.getOrderDto();

	}

	public boolean couponIsExpired(Coupon coupon) {
		Date currentDate = new Date();
		Date expirationDate = coupon.getExpirationDate();
		return expirationDate != null && currentDate.after(expirationDate);
	}

	public OrderDto increaseProductQuantity(AddProductInCartDto addProductInCartDto) {
		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(addProductInCartDto.getUserId(),
				OrderStatus.Pending);
		Optional<Product> optionalProduct = productRepository.findById(addProductInCartDto.getProductId());
		Optional<CartItems> optionalCartItem = cartItemsRepository.findByProductIdAndOrderIdAndUserId(
				optionalProduct.get().getId(), activeOrder.getId(), addProductInCartDto.getUserId());

		if (optionalCartItem.isPresent()) {
			CartItems cartItems = optionalCartItem.get();
			Product product = optionalProduct.get();

			activeOrder.setAmount(activeOrder.getAmount() + product.getPrice());
			activeOrder.setTotalAmount(activeOrder.getTotalAmount() + product.getPrice());

			cartItems.setQuantity(cartItems.getQuantity() + 1);

			if (activeOrder.getCoupon() != null) {
				double discountAmount = ((activeOrder.getCoupon().getDiscount() / 100.0)
						* activeOrder.getTotalAmount());
				double netAmount = activeOrder.getTotalAmount() - discountAmount;

				activeOrder.setAmount((long) netAmount);
				activeOrder.setDiscount((long) discountAmount);
			}

			cartItemsRepository.save(cartItems);
			orderRepository.save(activeOrder);
			return activeOrder.getOrderDto();
		}
		return null;
	}

	public OrderDto decreaseProductQuantity(AddProductInCartDto addProductInCartDto) {
		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(addProductInCartDto.getUserId(),
				OrderStatus.Pending);
		Optional<Product> optionalProduct = productRepository.findById(addProductInCartDto.getProductId());
		Optional<CartItems> optionalCartItem = cartItemsRepository.findByProductIdAndOrderIdAndUserId(
				optionalProduct.get().getId(), activeOrder.getId(), addProductInCartDto.getUserId());

		if (optionalCartItem.isPresent()) {
			CartItems cartItems = optionalCartItem.get();
			Product product = optionalProduct.get();

			// update amount
			activeOrder.setAmount(activeOrder.getAmount() - product.getPrice());
			activeOrder.setTotalAmount(activeOrder.getTotalAmount() - product.getPrice());

			// decrease quantity
			cartItems.setQuantity(cartItems.getQuantity() - 1);

			if (activeOrder.getCoupon() != null) {
				double discountAmount = ((activeOrder.getCoupon().getDiscount() / 100.0)
						* activeOrder.getTotalAmount());
				double netAmount = activeOrder.getTotalAmount() - discountAmount;

				activeOrder.setAmount((long) netAmount);
				activeOrder.setDiscount((long) discountAmount);
			}

			cartItemsRepository.save(cartItems);
			orderRepository.save(activeOrder);
			return activeOrder.getOrderDto();
		}
		return null;
	}

	public OrderDto placedOrder(PlaceOrderDto placeOrderDto) {
		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(placeOrderDto.getUserId(), OrderStatus.Pending);

		if (activeOrder == null) {
			log.info("There is no active pending order for the user with userId: {}", placeOrderDto.getUserId());
			return null;
		}

		Optional<User> optionalUser = userRepository.findById(placeOrderDto.getUserId());
		if (optionalUser.isPresent()) {
			activeOrder.setOrderDescription(placeOrderDto.getOrderDescription());

			// Update the active order with the new details
			activeOrder.setAddress(placeOrderDto.getAddress());
			activeOrder.setDate(new Date());
			activeOrder.setOrderStatus(OrderStatus.Placed);
			activeOrder.setTrackingId(UUID.randomUUID());

			// Save the updated order
			orderRepository.save(activeOrder);
			log.info("Updated order saved with ID: {}", activeOrder.getId());


			// Create a new empty pending order for the user
			Order newOrder = new Order();
			newOrder.setAmount(0L);
			newOrder.setTotalAmount(0L);
			newOrder.setDiscount(0L);
			newOrder.setUser(optionalUser.get());
			newOrder.setOrderStatus(OrderStatus.Pending);

			// Save the new pending order
			orderRepository.save(newOrder);
			log.info("new pending order created : {}",newOrder.toString());

			// Return the DTO of the active order
			return activeOrder.getOrderDto();
		}
		return null;
	}

	public List<OrderDto> getMyPlacedOrders(Long userId) {
		return orderRepository
				.findByUserIdAndOrderStatusIn(userId,
						List.of(OrderStatus.Shipped, OrderStatus.Placed, OrderStatus.Delivered))
				.stream().map(Order::getOrderDto).collect(Collectors.toList());
	}

	public OrderDto searchOrderByTrackingId(UUID trackingId) {
		Optional<Order> optionalOrder = orderRepository.findByTrackingId(trackingId);
        return optionalOrder.map(Order::getOrderDto).orElse(null);
    }


	public OrderDto deleteCartItem(Long userId, Long productId) {

		Order activeOrder = orderRepository.findByUserIdAndOrderStatus(userId, OrderStatus.Pending);

		if (activeOrder == null) {
			throw new ValidationException("No active cart found");
		}

		CartItems cartItem = cartItemsRepository
				.findByProductIdAndOrderIdAndUserId(
						productId,
						activeOrder.getId(),
						userId
				)
				.orElseThrow(() -> new ValidationException("Product not found in cart"));

		long itemTotalPrice = cartItem.getPrice() * cartItem.getQuantity();

		// update order prices
		activeOrder.setTotalAmount(activeOrder.getTotalAmount() - itemTotalPrice);
		activeOrder.setAmount(activeOrder.getAmount() - itemTotalPrice);

		// remove item
		cartItemsRepository.delete(cartItem);

		// recalc coupon if exists
		if (activeOrder.getCoupon() != null) {
			double discountAmount =
					(activeOrder.getCoupon().getDiscount() / 100.0) * activeOrder.getTotalAmount();

			activeOrder.setDiscount((long) discountAmount);
			activeOrder.setAmount((long) (activeOrder.getTotalAmount() - discountAmount));
		}

		orderRepository.save(activeOrder);
		return activeOrder.getOrderDto();
	}

}
