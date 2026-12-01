package sit.int261.mockexam.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "productlines")
public class ProductLine {
    @Id
    @Column(name = "product_line", nullable = false, length = 50)
    private String productLine;

    @Column(name = "text_description", length = 4000)
    private String textDescription;
}
