package poly.edu.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.config.AppProperties;
import poly.edu.dto.ProductFormDto;
import poly.edu.entity.Account;
import poly.edu.entity.Category;
import poly.edu.entity.Invoice;
import poly.edu.entity.Product;
import poly.edu.service.*;
import poly.edu.service.StoreContentService;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CategoryService categoryService;
    private final ProductService productService;
    private final AccountService accountService;
    private final InvoiceService invoiceService;
    private final AppProperties appProperties;
    private final StoreContentService contentService;

    /* ==================== 1. QUẢN LÝ LOẠI SẢN PHẨM ==================== */

    @GetMapping("/categories")
    public String categories(@RequestParam(name = "editId", required = false) String editId, Model model) {
        Category form = (editId != null && !editId.isBlank())
                ? categoryService.findById(editId).orElse(new Category())
                : new Category();
        model.addAttribute("categoryForm", form);
        model.addAttribute("categoryList", categoryService.findAll());
        model.addAttribute("viewName", "admin/categories");
        return "layout/main";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@Valid @ModelAttribute("categoryForm") Category form, BindingResult result,
                               Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("categoryList", categoryService.findAll());
            model.addAttribute("viewName", "admin/categories");
            return "layout/main";
        }
        form.setId(form.getId().trim().toUpperCase());
        form.setName(form.getName().trim());
        categoryService.save(form);
        ra.addFlashAttribute("successMsg", "Đã lưu loại sản phẩm: " + form.getId());
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") String id, RedirectAttributes ra) {
        try {
            categoryService.deleteById(id);
            ra.addFlashAttribute("successMsg", "Đã xóa loại sản phẩm: " + id);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Không thể xóa loại đang có sản phẩm.");
        }
        return "redirect:/admin/categories";
    }

    /* ==================== 2. QUẢN LÝ SẢN PHẨM ==================== */

    @GetMapping("/products")
    public String products(
            @RequestParam(name = "editId", required = false) Integer editId,
            @RequestParam(name = "sort", defaultValue = "id,desc") String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        ProductFormDto form = new ProductFormDto();
        if (editId != null) {
            productService.findById(editId).ifPresent(p -> {
                form.setId(p.getId());
                form.setName(p.getName());
                form.setImage(p.getImage());
                form.setPrice(p.getPrice());
                form.setStockQuantity(p.getStockQuantity());
                form.setDescription(p.getDescription());
                form.setActive(p.getActive());
                form.setCategoryId(p.getCategory().getId());
            });
        }

        String[] parts = sort.split(",");
        String prop = switch (parts[0]) {
            case "name" -> "name";
            case "price" -> "price";
            case "stockQuantity" -> "stockQuantity";
            default -> "id";
        };
        Sort.Direction dir = (parts.length > 1 && "asc".equalsIgnoreCase(parts[1]))
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(Math.max(0, page), 6, Sort.by(dir, prop));
        Page<Product> productPage = productService.findAll(pageable);

        model.addAttribute("productForm", form);
        model.addAttribute("productPage", productPage);
        model.addAttribute("sort", sort);
        model.addAttribute("viewName", "admin/products");
        return "layout/main";
    }

    @PostMapping("/products/save")
    public String saveProduct(@Valid @ModelAttribute("productForm") ProductFormDto form,
                              BindingResult bindingResult,
                              @RequestParam(name = "sort", defaultValue = "id,desc") String sort,
                              @RequestParam(name = "page", defaultValue = "0") int page,
                              Model model,
                              RedirectAttributes ra) throws IOException {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMsg", "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
            model.addAttribute("productPage", productService.findAll(PageRequest.of(Math.max(0, page), 6)));
            model.addAttribute("sort", sort);
            model.addAttribute("viewName", "admin/products");
            return "layout/main";
        }

        Category category = categoryService.findById(form.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy danh mục: " + form.getCategoryId()));

        Product entity = (form.getId() != null)
                ? productService.findById(form.getId()).orElse(new Product())
                : new Product();

        entity.setName(form.getName().trim());
        entity.setPrice(form.getPrice());
        entity.setStockQuantity(form.getStockQuantity());
        entity.setDescription(form.getDescription());
        entity.setActive(form.getActive() != null ? form.getActive() : true);
        entity.setCategory(category);

        MultipartFile file = form.getImageFile();
        if (file != null && !file.isEmpty()) {
            Path uploadDir = Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
            Files.createDirectories(uploadDir);
            String original = Path.of(file.getOriginalFilename() != null ? file.getOriginalFilename() : "img.png")
                    .getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
            String fileName = UUID.randomUUID().toString().substring(0, 8) + "_" + original;
            Files.copy(file.getInputStream(), uploadDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            entity.setImage("/uploads/" + fileName);
        } else if (form.getImage() != null && !form.getImage().isBlank()) {
            entity.setImage(form.getImage().trim());
        } else if (entity.getImage() == null || entity.getImage().isBlank()) {
            entity.setImage("/images/logo.png");
        }

        productService.save(entity);
        ra.addFlashAttribute("successMsg", "Đã lưu sản phẩm: " + entity.getName());
        return "redirect:/admin/products?sort=" + sort + "&page=" + page;
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Integer id, RedirectAttributes ra) {
        try {
            productService.deleteById(id);
            ra.addFlashAttribute("successMsg", "Đã xóa sản phẩm #" + id);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Không thể xóa sản phẩm đã xuất hiện trong hóa đơn.");
        }
        return "redirect:/admin/products";
    }

    /* ==================== 3. QUẢN LÝ KHO HÀNG ==================== */

    @GetMapping("/inventory")
    public String inventory(Model model) {
        model.addAttribute("products", productService.findAll(Sort.by(Sort.Direction.ASC, "id")));
        model.addAttribute("viewName", "admin/inventory");
        return "layout/main";
    }

    @PostMapping("/inventory/adjust")
    public String adjustInventory(@RequestParam("productId") Integer productId,
                                  @RequestParam("delta") int delta,
                                  RedirectAttributes ra) {
        Product p = productService.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm #" + productId));
        int next = Math.max(0, (p.getStockQuantity() != null ? p.getStockQuantity() : 0) + delta);
        p.setStockQuantity(next);
        productService.save(p);
        ra.addFlashAttribute("successMsg", "Đã cập nhật tồn kho \"" + p.getName() + "\" -> " + next);
        return "redirect:/admin/inventory";
    }

    /* ==================== 4. QUẢN LÝ TÀI KHOẢN ==================== */

    @GetMapping("/accounts")
    public String accounts(Model model) {
        model.addAttribute("accounts", accountService.findAll());
        model.addAttribute("viewName", "admin/accounts");
        return "layout/main";
    }

    @PostMapping("/accounts/{id}/update")
    public String updateAccountRoleStatus(@PathVariable("id") Integer id,
                                          @RequestParam("role") String role,
                                          @RequestParam("active") Boolean active,
                                          RedirectAttributes ra) {
        Account acc = accountService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản #" + id));
        String cleanRole = "ADMIN".equalsIgnoreCase(role) ? "ADMIN"
                : ("STAFF".equalsIgnoreCase(role) ? "STAFF" : "CUSTOMER");
        acc.setRole(cleanRole);
        acc.setActive(Boolean.TRUE.equals(active));
        accountService.save(acc);
        ra.addFlashAttribute("successMsg", "Đã cập nhật tài khoản " + acc.getUsername());
        return "redirect:/admin/accounts";
    }

    /* ==================== 5. QUẢN LÝ HÓA ĐƠN ==================== */

    @GetMapping("/invoices")
    public String invoices(@RequestParam(name = "status", required = false) String status, Model model) {
        var list = (status != null && !status.isBlank())
                ? invoiceService.findByStatusOrderByInvoiceDateDesc(status.trim().toUpperCase())
                : invoiceService.findAll(Sort.by(Sort.Direction.DESC, "id"));
        model.addAttribute("invoices", list);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("viewName", "admin/invoices");
        return "layout/main";
    }

    @PostMapping("/invoices/{id}/status")
    public String updateInvoiceStatus(@PathVariable("id") Long id,
                                      @RequestParam("status") String status,
                                      RedirectAttributes ra) {
        Invoice inv = invoiceService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn #" + id));
        inv.setStatus(status.trim().toUpperCase());
        invoiceService.save(inv);
        ra.addFlashAttribute("successMsg", "Đã cập nhật trạng thái hóa đơn #" + id + " -> " + inv.getStatus());
        return "redirect:/admin/invoices";
    }

    /* ==================== 6. KHUYẾN MÃI & BÀI VIẾT ==================== */

    @GetMapping("/promotions")
    public String promotions(Model model) {
        model.addAttribute("promotions", contentService.getPromotions());
        model.addAttribute("viewName", "admin/promotions");
        return "layout/main";
    }

    @PostMapping("/promotions/save")
    public String savePromotion(@RequestParam("code") String code,
                                @RequestParam("type") String type,
                                @RequestParam("discountLabel") String discountLabel,
                                @RequestParam("title") String title,
                                @RequestParam("expiresAt") String expiresAt,
                                RedirectAttributes ra) {
        if (code.isBlank() || code.trim().length() > 20 || title.isBlank() || discountLabel.isBlank()) {
            ra.addFlashAttribute("errorMsg", "Mã (tối đa 20 ký tự), tiêu đề và mức giảm không được để trống.");
            return "redirect:/admin/promotions";
        }
        contentService.addPromotion(code, type, discountLabel, title, expiresAt);
        ra.addFlashAttribute("successMsg", "Đã kích hoạt khuyến mãi: " + code.toUpperCase());
        return "redirect:/admin/promotions";
    }

    @PostMapping("/promotions/toggle")
    public String togglePromotion(@RequestParam("code") String code, RedirectAttributes ra) {
        contentService.togglePromotion(code);
        ra.addFlashAttribute("successMsg", "Đã đổi trạng thái mã " + code);
        return "redirect:/admin/promotions";
    }

    @GetMapping("/articles")
    public String articles(Model model) {
        model.addAttribute("articles", contentService.getArticles("Tất cả"));
        model.addAttribute("viewName", "admin/articles");
        return "layout/main";
    }

    @PostMapping("/articles/save")
    public String saveArticle(@RequestParam("title") String title,
                              @RequestParam("category") String category,
                              @RequestParam("excerpt") String excerpt,
                              @RequestParam("content") String content,
                              @RequestParam(name = "image", required = false) String image,
                              RedirectAttributes ra) {
        if (title.isBlank() || title.length() > 150 || excerpt.isBlank() || content.isBlank()) {
            ra.addFlashAttribute("errorMsg", "Tiêu đề (tối đa 150 ký tự), tóm tắt và nội dung không được để trống.");
            return "redirect:/admin/articles";
        }
        contentService.addArticle(title, category, excerpt, content, image);
        ra.addFlashAttribute("successMsg", "Đã đăng bài viết mới: " + title);
        return "redirect:/admin/articles";
    }

    @PostMapping("/articles/delete")
    public String deleteArticle(@RequestParam("id") String id, RedirectAttributes ra) {
        contentService.deleteArticle(id);
        ra.addFlashAttribute("successMsg", "Đã xóa bài viết.");
        return "redirect:/admin/articles";
    }

    /* ==================== 7. BÁO CÁO THỐNG KÊ ==================== */

    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("stats", invoiceService.getRevenueStatsByCategory());
        model.addAttribute("topCustomers", invoiceService.findTopVipCustomers());
        model.addAttribute("totalProducts", productService.count());
        model.addAttribute("totalAccounts", accountService.count());
        model.addAttribute("viewName", "admin/reports");
        return "layout/main";
    }
}