package com.thanhnh.smartinventory.audit.domain;

import com.thanhnh.smartinventory.common.domain.AuditableEntity;
import com.thanhnh.smartinventory.inventory.domain.Batch;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "cycle_count_items")
@SQLRestriction("deleted_at IS NULL")
public class CycleCountItem extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private CycleCountSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private Batch batch;

    @Column(name = "system_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal systemQty;

    @Column(name = "counted_qty", precision = 14, scale = 3)
    private BigDecimal countedQty;

    @Column(name = "variance_qty", precision = 14, scale = 3)
    private BigDecimal varianceQty;

    @Column(length = 500)
    private String note;
}
