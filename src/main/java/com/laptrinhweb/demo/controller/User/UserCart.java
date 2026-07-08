package com.laptrinhweb.demo.controller.User;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.laptrinhweb.demo.entity.Cart;
import com.laptrinhweb.demo.entity.Category;
import com.laptrinhweb.demo.entity.UserDtls;
import com.laptrinhweb.demo.repository.CartRepository;
import com.laptrinhweb.demo.service.CartService;
import com.laptrinhweb.demo.service.CategoryService;
import com.laptrinhweb.demo.service.UserService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/user")
public class UserCart {
    
    @Autowired
	private UserService userService;

	@Autowired
	private CartService cartService;

	@Autowired
	private CartRepository cartRepository;

	@Autowired
	private CategoryService categoryService;

	@ModelAttribute
	public void getUserDetails(Principal p, Model m) {
		if (p != null) {
			String email = p.getName();
			UserDtls userDtls = userService.getUserByEmail(email);
			m.addAttribute("user", userDtls);
			Integer countCart = cartService.getCountCart(userDtls.getId());
			m.addAttribute("countCart", countCart);
		}

		List<Category> allActiveCategory = categoryService.getAllActiveCategory();
		m.addAttribute("categorys", allActiveCategory);
	}

    @GetMapping("/addCart")
	public String addToCart(@RequestParam Integer pid, @RequestParam Integer uid, HttpSession session) {
		Cart saveCart = cartService.saveCart(pid, uid);

		if (ObjectUtils.isEmpty(saveCart)) {
			session.setAttribute("errorMsg", "Thêm sản phẩm vào giỏ hàng không thành công");
		} else {
			session.setAttribute("succMsg", "Thêm sản phẩm vào giỏ hàng thành công");
		}
		return "redirect:/product/" + pid;
	}

	@GetMapping("/cart")
	public String loadCartPage(Principal p, Model m) {

		UserDtls user = getLoggedInUserDetails(p);
		List<Cart> carts = cartService.getCartsByUser(user.getId());
		m.addAttribute("carts", carts);
		if (carts.size() > 0) {
			Double totalOrderPrice = carts.get(carts.size() - 1).getTotalOrderPrice();
			m.addAttribute("totalOrderPrice", totalOrderPrice);
		} else {
			m.addAttribute("totalOrderPrice", 0.0);
		}
		return "shoping-cart";
	}

	@GetMapping("/cartQuantityUpdate")
	public String updateCartQuantity(@RequestParam String sy, 
									@RequestParam Integer cid, 
									@RequestParam(required = false) Integer qty,
									HttpSession session) {
		boolean success = cartService.updateQuantityWithValidation(sy, cid, qty);
		if (!success) {
			session.setAttribute("errorMsg", "Số lượng hàng không đủ");
		}
		return "redirect:/user/cart";
	}


	@GetMapping("/deleteCart")
	public String deleteCart(@RequestParam Integer cid) {
		Cart cart = cartRepository.findById(cid).get();
		cartRepository.delete(cart);
		return "redirect:/user/cart";
	}

	private UserDtls getLoggedInUserDetails(Principal p) {
		String email = p.getName();
		UserDtls userDtls = userService.getUserByEmail(email);
		return userDtls;
	}
}
