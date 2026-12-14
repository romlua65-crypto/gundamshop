package poly.edu.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.config.AppProperties;
import poly.edu.dto.CartItemDto;
import poly.edu.dto.CheckoutFormDto;
import poly.edu.entity.Account;
import poly.edu.entity.Invoice;
import poly.edu.interceptor.AuthInterceptor;


import poly.edu.service.CartService;
import poly.edu.service.InvoiceService;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class OrderCheckoutController {

    private final CartService cartService;
    private final InvoiceService invoiceService;
    private final AppProperties appProperties;

    private Account currentUser(HttpSession session) {
        return (Account) session.getAttribute(AuthInterceptor.AUTH_SESSION_KEY);
    }

    @GetMapping("/checkout")
    public String checkoutForm(HttpSession session, Model model, RedirectAttributes ra) {
        List<CartItemDto> items = cartService.getItems(session);
        if (items.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "Giỏ hàng đang trống, hãy chọn sản phẩm trước khi đặt mua.");
            return "redirect:/catalog";
        }
        Account user = currentUser(session);
        CheckoutFormDto form = new CheckoutFormDto();
        if (user != null) {
            form.setReceiverName(user.getFullname());
            form.setReceiverPhone(user.getPhone());
            form.setReceiverEmail(user.getEmail());
        }
        String voucher = (String) session.getAttribute(ApiStoreController.SESSION_VOUCHER_KEY);
        form.setVoucherCode(voucher);

        double rawTotal = cartService.getTotalAmount(session);
        double discount = ApiStoreController.calculateDiscount(voucher, rawTotal);

        model.addAttribute("cartItems", items);
        model.addAttribute("cartTotal", rawTotal);
        model.addAttribute("voucherDiscount", discount);
        model.addAttribute("finalTotal", Math.max(0.0, rawTotal - discount));
        model.addAttribute("checkoutForm", form);
        model.addAttribute("bank", appProperties.getBank());
        model.addAttribute("viewName", "booking/checkout");
        return "layout/main";
    }

    @PostMapping("/checkout")
    public String processCheckout(@Valid @ModelAttribute("checkoutForm") CheckoutFormDto form,
                                  BindingResult bindingResult,
                                  HttpSession session,
                                  Model model,
                                  RedirectAttributes ra) {
        List<CartItemDto> items = cartService.getItems(session);
        if (items.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "Giỏ hàng đang trống.");
            return "redirect:/catalog";
        }
        double rawTotal = cartService.getTotalAmount(session);
        String voucher = (form.getVoucherCode() != null && !form.getVoucherCode().isBlank())
                ? form.getVoucherCode().trim().toUpperCase()
                : (String) session.getAttribute(ApiStoreController.SESSION_VOUCHER_KEY);
        double discount = ApiStoreController.calculateDiscount(voucher, rawTotal);

        if (bindingResult.hasErrors()) {
            model.addAttribute("cartItems", items);
            model.addAttribute("cartTotal", rawTotal);
            model.addAttribute("voucherDiscount", discount);
            model.addAttribute("finalTotal", Math.max(0.0, rawTotal - discount));
            model.addAttribute("bank", appProperties.getBank());
            model.addAttribute("viewName", "booking/checkout");
            return "layout/main";
        }

        try {
            Account user = currentUser(session);
            boolean paid = "VIETQR_BIDV".equalsIgnoreCase(form.getPaymentMethod());
            StringBuilder fullNote = new StringBuilder();
            fullNote.append("Người nhận: ").append(form.getReceiverName().trim())
                    .append(" | SĐT: ").append(form.getReceiverPhone().trim());
            if (form.getReceiverEmail() != null && !form.getReceiverEmail().isBlank()) {
                fullNote.append(" | Email: ").append(form.getReceiverEmail().trim());
            }
            if (discount > 0) {
                fullNote.append(" | Voucher ").append(voucher).append(" (-").append((long) discount).append("đ)");
            }
            if (form.getNote() != null && !form.getNote().isBlank()) {
                fullNote.append(" | Ghi chú: ").append(form.getNote().trim());
            }
            String safeNote = fullNote.length() > 255 ? fullNote.substring(0, 255) : fullNote.toString();

            Invoice saved = invoiceService.createFromCart(
                    user, items, form.getShippingAddress().trim(), safeNote, paid);
            cartService.clear(session);
            session.removeAttribute(ApiStoreController.SESSION_VOUCHER_KEY);
            ra.addFlashAttribute("successMsg", "Đặt hàng thành công! Mã hóa đơn #" + saved.getId());
            return "redirect:/orders/" + saved.getId();
        } catch (Exception e) {
            model.addAttribute("errorMsg", e.getMessage());
            model.addAttribute("cartItems", items);
            model.addAttribute("cartTotal", rawTotal);
            model.addAttribute("voucherDiscount", discount);
            model.addAttribute("finalTotal", Math.max(0.0, rawTotal - discount));
            model.addAttribute("bank", appProperties.getBank());
            model.addAttribute("viewName", "booking/checkout");
            return "layout/main";
        }
    }

    @GetMapping("/orders")
    public String listOrders(HttpSession session, Model model) {
        Account user = currentUser(session);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
        List<Invoice> invoices = isAdmin
                ? invoiceService.findAll()
                : invoiceService.findByAccount_IdOrderByInvoiceDateDesc(user.getId());

        model.addAttribute("invoices", invoices);
        model.addAttribute("viewName", "booking/list");
        return "layout/main";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable("id") Long id, HttpSession session, Model model, RedirectAttributes ra) {
        Account user = currentUser(session);
        Invoice invoice = invoiceService.findById(id).orElse(null);
        if (invoice == null) {
            ra.addFlashAttribute("errorMsg", "Không tìm thấy hóa đơn #" + id);
            return "redirect:/orders";
        }
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
        boolean isOwner = invoice.getAccount() != null && invoice.getAccount().getId().equals(user.getId());
        if (!isAdmin && !isOwner) {
            return "redirect:/auth/access-denied";
        }
        model.addAttribute("invoice", invoice);
        model.addAttribute("details", invoiceService.findByInvoice_Id(id));
        model.addAttribute("viewName", "booking/detail");
        return "layout/main";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancelOrder(@PathVariable("id") Long id, HttpSession session, RedirectAttributes ra) {
        try {
            invoiceService.cancelInvoice(id, currentUser(session));
            ra.addFlashAttribute("successMsg", "Đã hủy hóa đơn #" + id + " và hoàn lại tồn kho.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", e.getMessage());
        }
        return "redirect:/orders";
    }
}