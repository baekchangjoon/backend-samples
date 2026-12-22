package io.graphrag.sample.orders;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sku")
public class SkuRecord {

    @Id
    private String code;

    protected SkuRecord() {
    }

    public SkuRecord(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
