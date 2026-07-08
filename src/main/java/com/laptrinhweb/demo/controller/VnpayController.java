package com.laptrinhweb.demo.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.laptrinhweb.demo.entity.Cart;
import com.laptrinhweb.demo.entity.OrderRequest;
import com.laptrinhweb.demo.service.CartService;
import com.laptrinhweb.demo.service.OrderService;
import com.laptrinhweb.demo.service.VnPayService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class VnpayController {

    @Autowired
    private VnPayService vnPayService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @PostMapping("/user/initiate-payment")
    public String payment(
            @ModelAttribute OrderRequest orderRequest,
            Principal principal,
            HttpServletRequest request,
            HttpSession session) {

        if (principal == null) {
            return "redirect:/login";
        }

        Integer userId = orderService.getUserIdByEmail(principal.getName());
        if (userId == null) {
            return "redirect:/login";
        }

        List<Cart> carts = cartService.getCartsByUser(userId);
        double orderPrice = carts.stream()
                .mapToDouble(c -> c.getProduct().getDiscountPrice() * c.getQuantity())
                .sum();

        // Cộng thuế/cước nếu cần
        double totalOrderValue = (orderPrice + 100) * 100;

        long amount = Math.round(totalOrderValue);

        session.setAttribute("pendingOrder", orderRequest);
        session.setAttribute("pendingOrderUserId", userId);
        session.setAttribute("pendingOrderAmount", amount);

        String url = vnPayService.createPaymentUrl(amount, request);
        return "redirect:" + url;
    }

    @GetMapping("/user/payment-return")
    public String paymentReturn(HttpServletRequest request, HttpSession session, Principal principal) {

        System.out.println("===== VNPay Response =====");
        request.getParameterMap().forEach((key, value) -> System.out.println(key + " = " + value[0]));

        String responseCode = request.getParameter("vnp_ResponseCode");
        if ("00".equals(responseCode)) {
            System.out.println("Thanh toán thành công");

            OrderRequest pendingOrder = (OrderRequest) session.getAttribute("pendingOrder");
            Integer userId = (Integer) session.getAttribute("pendingOrderUserId");

            if (userId == null && principal != null) {
                userId = orderService.getUserIdByEmail(principal.getName());
            }

            if (pendingOrder != null && userId != null) {
                try {
                    orderService.saveOrder(userId, pendingOrder);
                } catch (Exception e) {
                    e.printStackTrace();
                     return "redirect:/user/fail";
                }
                session.removeAttribute("pendingOrder");
                session.removeAttribute("pendingOrderUserId");
                session.removeAttribute("pendingOrderAmount");
            }

            return "redirect:/user/success";
        }

        return "redirect:/user/fail";
    }
}

