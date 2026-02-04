	package com.aryan.ecom.model;

	import lombok.AllArgsConstructor;
	import lombok.Builder;
	import lombok.NoArgsConstructor;
	import org.hibernate.annotations.OnDelete;
	import org.hibernate.annotations.OnDeleteAction;

	import com.aryan.ecom.dto.CartItemsDto;

	import jakarta.persistence.Entity;
	import jakarta.persistence.FetchType;
	import jakarta.persistence.GeneratedValue;
	import jakarta.persistence.GenerationType;
	import jakarta.persistence.Id;
	import jakarta.persistence.JoinColumn;
	import jakarta.persistence.ManyToOne;
	import jakarta.persistence.OneToOne;
	import lombok.Data;

	@Entity
	@Data
	@AllArgsConstructor
	@Builder
	@NoArgsConstructor
	public class CartItems {
		@Id
		@GeneratedValue(strategy = GenerationType.IDENTITY)
		private Long id;

		private Long price;

		private Long quantity;

		@ManyToOne(fetch = FetchType.LAZY, optional = false)
		@JoinColumn(name = "product_id", nullable = false)
		@OnDelete(action = OnDeleteAction.CASCADE)
		private Product product;

		@ManyToOne(fetch = FetchType.LAZY, optional = false)
		@JoinColumn(name = "user_id", nullable = false)
		@OnDelete(action = OnDeleteAction.CASCADE)
		private User user;

		@ManyToOne(fetch = FetchType.LAZY)   // <-- FIX HERE
		@JoinColumn(name = "order_id")      // link to the order
		private Order order;


		public CartItemsDto getCartDto() {
			return CartItemsDto.builder()
					.id(id)
					.price(price)
					.quantity(quantity)
					.productId(product != null ? product.getId() : null)
					.orderId(order != null ? order.getId() : null)
					.productName(product != null ? product.getName() : "Unknown")
					.returnedImage(product != null && product.getImg() != null ? product.getImg() : new byte[0])
					.userId(user != null ? user.getId() : null)
					.build();
		}



	}
