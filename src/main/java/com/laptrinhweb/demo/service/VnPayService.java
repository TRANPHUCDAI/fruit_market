package com.laptrinhweb.demo.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.laptrinhweb.demo.config.VnPayConfig;
import com.laptrinhweb.demo.entity.OrderRequest;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class VnPayService {
     @Autowired
    private VnPayConfig config;

    public String createPaymentUrl(long amount, HttpServletRequest request) {

        try {
            // ====== 1. Tạo mã đơn ======
            String vnp_TxnRef = String.valueOf(System.currentTimeMillis());

            // ====== 2. Lấy IP ======
            String vnp_IpAddr = request.getHeader("X-FORWARDED-FOR");
            if (vnp_IpAddr == null || vnp_IpAddr.isEmpty()) {
                vnp_IpAddr = request.getRemoteAddr();
            }
            if ("0:0:0:0:0:0:0:1".equals(vnp_IpAddr)) {
                vnp_IpAddr = "127.0.0.1";
            }

            // ====== 3. Tạo params ======
            Map<String, String> vnp_Params = new HashMap<>();

            vnp_Params.put("vnp_Version", "2.1.0");
            vnp_Params.put("vnp_Command", "pay");
            vnp_Params.put("vnp_TmnCode", config.getTmnCode());

            vnp_Params.put("vnp_Amount", String.valueOf(amount));
            vnp_Params.put("vnp_CurrCode", "VND");

            vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
            vnp_Params.put("vnp_OrderInfo", "Thanh toan don hang");
            vnp_Params.put("vnp_OrderType", "other");

            vnp_Params.put("vnp_Locale", "vn");
            vnp_Params.put("vnp_ReturnUrl", config.getReturnUrl());
            vnp_Params.put("vnp_IpAddr", vnp_IpAddr);

            // ====== 4. Thời gian ======
            SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
            formatter.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));

            Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));

            vnp_Params.put("vnp_CreateDate", formatter.format(cld.getTime()));

            cld.add(Calendar.MINUTE, 15);
            vnp_Params.put("vnp_ExpireDate", formatter.format(cld.getTime()));

            // ====== 5. SORT KEY ======
            List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
            Collections.sort(fieldNames);

            StringBuilder hashData = new StringBuilder();
            StringBuilder query = new StringBuilder();

            for (String field : fieldNames) {
                String value = vnp_Params.get(field);
                if (value != null && !value.isEmpty()) {

                    // HASH DATA (không encode field(key) nhưng encode value)
                    hashData.append(field)
                            .append("=")
                            .append(URLEncoder.encode(value, StandardCharsets.US_ASCII.toString()))
                            .append("&");

                    // QUERY (encode cả field(key) + value)
                    query.append(URLEncoder.encode(field, StandardCharsets.US_ASCII.toString()))
                            .append("=")
                            .append(URLEncoder.encode(value, StandardCharsets.US_ASCII.toString()))
                            .append("&");
                }
            }

            // Xóa & cuối
            if (hashData.length() > 0) hashData.deleteCharAt(hashData.length() - 1);
            if (query.length() > 0) query.deleteCharAt(query.length() - 1);

            // ====== 7. Tạo chữ ký ======
            String secureHash = hmacSHA512(config.getHashSecret(), hashData.toString());

            // ====== 8. THÊM HASH TYPE (QUAN TRỌNG) ======
            query.append("&vnp_SecureHash=").append(secureHash);

            // ====== 9. URL cuối ======
            String paymentUrl = config.getPayUrl() + "?" + query.toString();

            // ====== DEBUG ======
            System.out.println("====== HASH DATA ======");
            System.out.println(hashData.toString());
            System.out.println("====== PAYMENT URL ======");
            System.out.println(paymentUrl);
            System.out.println("====== SECRET KEY ======");
            System.out.println("[" + config.getHashSecret() + "]");
            System.out.println("====== TMNCODE ======");
            System.out.println("[" + config.getTmnCode() + "]");

            return paymentUrl;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    // ====== HMAC SHA512 ======
    private String hmacSHA512(String key, String data) throws Exception {

        Mac mac = Mac.getInstance("HmacSHA512");
        SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");

        mac.init(secretKey);

        byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

        StringBuilder hash = new StringBuilder();

        for (byte b : rawHmac) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hash.append('0');
            hash.append(hex);
        }

        return hash.toString();
    }

}
