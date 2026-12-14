package poly.edu.entity;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "Categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "products")
@EqualsAndHashCode(of = "id")
public class Category {

    @Id
    @Column(name = "Id", length = 20, nullable = false)
    @NotBlank(message = "Mã loại không được để trống")
    @Size(max = 20, message = "Mã loại tối đa 20 ký tự")
    @Pattern(regexp = "^\\s*[A-Za-z0-9_-]*\\s*$", message = "Mã loại chỉ gồm chữ, số, _ và -")
    private String id;

    @Column(name = "Name", length = 100, nullable = false)
    @NotBlank(message = "Tên loại không được để trống")
    @Size(max = 100, message = "Tên loại tối đa 100 ký tự")
    private String name;

    @Column(name = "Description", length = 255)
    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    @OneToMany(mappedBy = "category", fetch = FetchType.LAZY)
    private List<Product> products;
}
