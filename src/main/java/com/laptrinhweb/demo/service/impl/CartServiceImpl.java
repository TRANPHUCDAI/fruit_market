package com.laptrinhweb.demo.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import com.laptrinhweb.demo.entity.Cart;
import com.laptrinhweb.demo.entity.Product;
import com.laptrinhweb.demo.entity.UserDtls;
import com.laptrinhweb.demo.repository.CartRepository;
import com.laptrinhweb.demo.repository.ProductRepository;
import com.laptrinhweb.demo.repository.UserRepository;
import com.laptrinhweb.demo.service.CartService;

@Service
public class CartServiceImpl implements CartService {

	@Autowired
	private CartRepository cartRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ProductRepository productRepository;

	@Override
	public Cart saveCart(Integer productId, Integer userId) {

		UserDtls userDtls = userRepository.findById(userId).get();
		Product product = productRepository.findById(productId).get();

		if (product.getExpiryDate().isBefore(LocalDate.now())) {
			return null; // Product is expired
		}

		Cart cartStatus = cartRepository.findByProductIdAndUserId(productId, userId);

		Cart cart = null;

		if (ObjectUtils.isEmpty(cartStatus)) {
			cart = new Cart();
			cart.setProduct(product);
			cart.setUser(userDtls);
			cart.setQuantity(1);
			cart.setTotalPrice(1 * product.getDiscountPrice());
		} else {
			cart = cartStatus;
			cart.setQuantity(cart.getQuantity() + 1);
			cart.setTotalPrice(cart.getQuantity() * cart.getProduct().getDiscountPrice());
		}
		Cart saveCart = cartRepository.save(cart);

		return saveCart;
	}

	@Override
	public List<Cart> getCartsByUser(Integer userId) {
		List<Cart> carts = cartRepository.findByUserId(userId);

		Double totalOrderPrice = 0.0;
		List<Cart> updateCarts = new ArrayList<>();
		for (Cart c : carts) {
		if (c.getProduct().getExpiryDate().isAfter(LocalDate.now())) {
				Double totalPrice = (c.getProduct().getDiscountPrice() * c.getQuantity());
				c.setTotalPrice(totalPrice);
				totalOrderPrice = totalOrderPrice + totalPrice;
				c.setTotalOrderPrice(totalOrderPrice);
				updateCarts.add(c);
			}
		}

		return updateCarts;
	}

	@Override
	public Integer getCountCart(Integer userId) {
		List<Cart> carts = getCartsByUser(userId);
		return carts.size();
	}

	@Override
	public void updateQuantity(String sy, Integer cid, Integer qty) {
		Cart cart = cartRepository.findById(cid).orElse(null);
		if (cart == null) return;

		int updateQuantity = cart.getQuantity();

		if (sy.equalsIgnoreCase("de")) {
			updateQuantity--;
		} else if (sy.equalsIgnoreCase("in")) {
			updateQuantity++;
		} else if (sy.equalsIgnoreCase("set") && qty != null) {
			updateQuantity = qty;
		}

		if (updateQuantity <= 0) {
			cartRepository.delete(cart);
		} else {
			cart.setQuantity(updateQuantity);
			cartRepository.save(cart);
		}
	}

	@Override
	public boolean updateQuantityWithValidation(String sy, Integer cid, Integer qty) {
		Cart cart = cartRepository.findById(cid).orElse(null);
		if (cart == null) return false;

		int updateQuantity = cart.getQuantity();
		int stock = cart.getProduct().getStock();

		if (sy.equalsIgnoreCase("de")) {
			updateQuantity--;
		} else if (sy.equalsIgnoreCase("in")) {
			updateQuantity++;
		} else if (sy.equalsIgnoreCase("set") && qty != null) {
			updateQuantity = qty;
		}

		if (updateQuantity > stock) {
			return false; // Không đủ hàng
		}

		if (updateQuantity <= 0) {
			cartRepository.delete(cart);
		} else {
			cart.setQuantity(updateQuantity);
			cartRepository.save(cart);
		}
		return true;
	}

	@Override
	public List<Cart> getCartsByIds(List<Integer> ids) {
		return cartRepository.findAllById(ids);
	}


}
