package com.thanhnh.smartinventory.audit.domain;

import com.thanhnh.smartinventory.common.domain.AuditableEntity;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.domain.Zone;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "cycle_count_sessions")
@SQLRestriction("deleted_at IS NULL")
public class CycleCountSession extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "session_number", nullable = false, unique = true, length = 40)
    private String sessionNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @Column(name = "blind_count", nullable = false)
    private boolean blindCount = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CycleCountStatus status = CycleCountStatus.OPEN;

    @Column(name = "assigned_to", length = 80)
    private String assignedTo;

    @Column(name = "approved_by", length = 80)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(length = 500)
    private String note;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<CycleCountItem> items = new LinkedHashSet<>();

    public void addItem(CycleCountItem item) {
        item.setSession(this);
        items.add(item);
    }
}
