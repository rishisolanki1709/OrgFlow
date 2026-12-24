package com.orgflow.orgflow.repository;

import com.orgflow.orgflow.entity.Enquiry;
import com.orgflow.orgflow.entity.EnquiryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnquiryRepository extends JpaRepository<Enquiry, Long> {
    List<Enquiry> findTop10ByOrderByEnquiryDateDesc();
    long countByStatus(EnquiryStatus status);
}
