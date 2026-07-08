package com.laptrinhweb.demo.controller.Admin;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.laptrinhweb.demo.entity.Category;
import com.laptrinhweb.demo.entity.ProductOrder;
import com.laptrinhweb.demo.entity.UserDtls;
import com.laptrinhweb.demo.service.CartService;
import com.laptrinhweb.demo.service.CategoryService;
import com.laptrinhweb.demo.service.OrderService;
import com.laptrinhweb.demo.service.UserService;
import com.laptrinhweb.demo.util.CommonUtil;
import com.laptrinhweb.demo.util.OrderStatus;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin")
public class AdminOrder {

    @Autowired
	private CategoryService categoryService;

	@Autowired
	private UserService userService;

	@Autowired
	private CartService cartService;

	@Autowired
	private OrderService orderService;

	@Autowired
	private CommonUtil commonUtil;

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

    @GetMapping("/orders")
	public String getAllOrders(Model m, @RequestParam(name = "pageNo", defaultValue = "0") Integer pageNo,
			@RequestParam(name = "pageSize", defaultValue = "100") Integer pageSize) {

		Page<ProductOrder> page = orderService.getAllOrdersPagination(pageNo, pageSize);
		Map<String, List<ProductOrder>> groupedOrders = new LinkedHashMap<>();
		Map<String, Double> orderTotalMap = new HashMap<>();

		// Nhóm các đơn hàng theo orderId và tính tổng tiền cho mỗi orderId
		for (ProductOrder order : page.getContent()) {
			groupedOrders
				.computeIfAbsent(order.getOrderId(), k -> new ArrayList<>())
				.add(order);

			double totalPrice = order.getQuantity() * order.getPrice();
			orderTotalMap.put(order.getOrderId(), orderTotalMap.getOrDefault(order.getOrderId(), 0.0) + totalPrice);
		}

		// Sort groupedOrders by orderDate DESC
		List<Map.Entry<String, List<ProductOrder>>> sortedEntries = groupedOrders.entrySet().stream()
			.sorted((e1, e2) -> e2.getValue().get(0).getOrderDate().compareTo(e1.getValue().get(0).getOrderDate()))
			.collect(Collectors.toList());

		Map<String, List<ProductOrder>> sortedGroupedOrders = new LinkedHashMap<>();
		for (Map.Entry<String, List<ProductOrder>> entry : sortedEntries) {
			sortedGroupedOrders.put(entry.getKey(), entry.getValue());
		}

		m.addAttribute("groupedOrders", sortedGroupedOrders);
		m.addAttribute("orderTotalMap", orderTotalMap);
		m.addAttribute("srch", false);
		m.addAttribute("pageNo", page.getNumber());
		m.addAttribute("pageSize", pageSize);
		m.addAttribute("totalElements", page.getTotalElements());
		m.addAttribute("totalPages", page.getTotalPages());
		m.addAttribute("isFirst", page.isFirst());
		m.addAttribute("isLast", page.isLast());

		return "admin/orders";
	}

	@PostMapping("/update-order-status")
	public String updateOrderStatus(@RequestParam Integer id, @RequestParam Integer st, HttpSession session) {

		OrderStatus[] values = OrderStatus.values();
		String status = null;

		for (OrderStatus orderSt : values) {
			if (orderSt.getId().equals(st)) {
				status = orderSt.getName();
			}
		}

		ProductOrder updateOrder = orderService.updateOrderStatus(id, status);

		try {
			commonUtil.sendMailForProductOrder(updateOrder, status);
		} catch (Exception e) {
			e.printStackTrace();
		}

		if (!ObjectUtils.isEmpty(updateOrder)) {
			session.setAttribute("succMsg", "Cập nhật thành công");
		} else {
			session.setAttribute("errorMsg", "Cập nhật không thành công");
		}
		return "redirect:/admin/orders";
	}

	@GetMapping("/search-order")
	public String searchProduct(@RequestParam String orderId, Model m, HttpSession session,
			@RequestParam(name = "pageNo", defaultValue = "0") Integer pageNo,
			@RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {

		if (orderId != null && orderId.length() > 0) {

			List<ProductOrder> order = orderService.getOrdersByOrderId(orderId.trim());

			if (ObjectUtils.isEmpty(order)) {
				session.setAttribute("errorMsg", "Id đơn hàng không dúng");
				m.addAttribute("orderDtls", null);
			} else {
				m.addAttribute("orderDtls", order);
			}

			m.addAttribute("srch", true);
		} else {

			Page<ProductOrder> page = orderService.getAllOrdersPagination(pageNo, pageSize);
			Map<String, Double> orderTotalMap = new HashMap<>();
			for (ProductOrder order : page.getContent()) {	
				double totalPrice = order.getQuantity() * order.getPrice();
				orderTotalMap.put(order.getOrderId(), orderTotalMap.getOrDefault(order.getOrderId(), 0.0) + totalPrice);
			}
			m.addAttribute("orders", page);
			m.addAttribute("orderTotalMap", orderTotalMap);
			m.addAttribute("srch", false);

			m.addAttribute("pageNo", page.getNumber());
			m.addAttribute("pageSize", pageSize);
			m.addAttribute("totalElements", page.getTotalElements());
			m.addAttribute("totalPages", page.getTotalPages());
			m.addAttribute("isFirst", page.isFirst());
			m.addAttribute("isLast", page.isLast());

		}
		return "admin/orders";

	}
}
