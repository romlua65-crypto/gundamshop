package poly.edu.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import poly.edu.entity.Product;

import java.time.Duration;
import java.util.*;

/** Gọi Gemini để trả lời chat, kèm danh sách sản phẩm lấy từ database. */
@Slf4j
@Service
public class GeminiService {

    private final String apiKey;
    private final String model;
    private final RestClient client;

    public GeminiService(@Value("${app.gemini.api-key:}") String apiKey,
                         @Value("${app.gemini.model:gemini-3.5-flash-lite}") String model) {
        this.apiKey = apiKey;
        this.model = model;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    /** Trả về null khi chưa có key hoặc gọi lỗi, để controller dùng câu trả lời theo từ khóa. */
    public String ask(List<Map<String, Object>> history, String message, List<Product> products) {
        if (apiKey.isBlank()) return null;

        StringBuilder system = new StringBuilder("""
                Bạn là trợ lý của DEVHOBBY Gundam Store. Trả lời ngắn gọn, thân thiện, bằng ngôn ngữ của khách,
                văn bản thuần (không dùng Markdown). Chỉ giới thiệu sản phẩm, giá, tồn kho có trong danh sách dưới đây
                và ghi đúng tên sản phẩm. Không biết thì nói không biết.
                Đơn từ 1.000.000đ được miễn phí ship. Thanh toán COD hoặc VietQR BIDV. Hotline/Zalo: 0584477051.
                Danh sách sản phẩm:
                """);
        for (Product p : products) {
            system.append("- ").append(p.getName()).append(" | giá ").append(String.format("%.0f", p.getPrice()))
                    .append("đ | tồn ").append(p.getStockQuantity()).append('\n');
        }

        List<Map<String, Object>> contents = new ArrayList<>(history);
        contents.add(turn("user", message));
        try {
            Map<?, ?> body = client.post()
                    .uri("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(Map.of(
                            "systemInstruction", Map.of("parts", List.of(Map.of("text", system.toString()))),
                            "contents", contents))
                    .retrieve()
                    .body(Map.class);

            Map<?, ?> candidate = (Map<?, ?>) ((List<?>) body.get("candidates")).get(0);
            List<?> parts = (List<?>) ((Map<?, ?>) candidate.get("content")).get("parts");
            StringBuilder text = new StringBuilder();
            for (Object part : parts) {
                Object value = ((Map<?, ?>) part).get("text");
                if (value != null) text.append(value);
            }
            return text.isEmpty() ? null : text.toString().trim();
        } catch (Exception e) {
            log.warn("Gemini lỗi: {}", e.getMessage());
            return null;
        }
    }

    public static Map<String, Object> turn(String role, String text) {
        return new HashMap<>(Map.of("role", role, "parts", new ArrayList<>(List.of(new HashMap<>(Map.of("text", text))))));
    }
}
