package poly.edu.controller;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.service.StaffService;
import poly.edu.service.CartService;

import java.time.LocalDate;

@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final StaffService staffService;

    @GetMapping
    public String viewCart(HttpSession session, Model model) {
        model.addAttribute("cartItems", cartService.getItems(session));
        model.addAttribute("cartTotal", cartService.getTotalAmount(session));
        model.addAttribute("staffs", staffService.findByActiveTrue());
        model.addAttribute("viewName", "cart/index");
        return "layout/main";
    }

    @PostMapping("/add")
    public String add(@RequestParam("productId") Integer productId,
                      @RequestParam(name = "quantity", defaultValue = "1") int quantity,
                      HttpSession session,
                      RedirectAttributes ra) {
        try {
            cartService.addProduct(session, productId, quantity);
            ra.addFlashAttribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/update")
    public String update(@RequestParam("productId") Integer productId,
                         @RequestParam(name = "quantity", required = false) Integer quantity,
                         @RequestParam(name = "staffId", required = false) Integer staffId,
                         @RequestParam(name = "deliveryDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deliveryDate,
                         @RequestParam(name = "deliverySlot", required = false) String deliverySlot,
                         HttpSession session,
                         RedirectAttributes ra) {
        String error = null;
        if (quantity != null && (quantity < 0 || quantity > 99)) {
            error = "Số lượng phải từ 0 đến 99.";
        } else if (deliveryDate != null && deliveryDate.isBefore(LocalDate.now())) {
            error = "Ngày giao không được ở quá khứ.";
        } else if (deliverySlot != null && deliverySlot.length() > 20) {
            error = "Khung giờ không hợp lệ.";
        }
        if (error == null) {
            try {
                cartService.updateItem(session, productId, quantity, staffId, deliveryDate, deliverySlot);
                ra.addFlashAttribute("successMsg", "Đã cập nhật thông tin trong giỏ hàng.");
            } catch (IllegalArgumentException e) {
                error = e.getMessage();
            }
        }
        if (error != null) {
            ra.addFlashAttribute("errorMsg", error);
        }
        return "redirect:/cart";
    }

    @PostMapping("/remove/{productId}")
    public String remove(@PathVariable("productId") Integer productId,
                         HttpSession session,
                         RedirectAttributes ra) {
        cartService.removeItem(session, productId);
        ra.addFlashAttribute("successMsg", "Đã xóa sản phẩm khỏi giỏ hàng.");
        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clear(HttpSession session, RedirectAttributes ra) {
        cartService.clear(session);
        ra.addFlashAttribute("successMsg", "Đã làm trống giỏ hàng.");
        return "redirect:/cart";
    }
}