package com.project.crms.repositories;

import com.project.crms.model.PaymentLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentLogRepository extends JpaRepository<PaymentLog, Integer> {
    List<PaymentLog> findByInvoiceIdOrderByPaymentDateDesc(Integer invoiceId);
}
