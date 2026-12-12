package org.hr.domain.training;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Converter JPA pentru Value Object-ul {@link CertificateNumber}: se stocheaza ca text (CERT-JAVA-101-12-7). */
@Converter
public class CertificateNumberConverter implements AttributeConverter<CertificateNumber, String> {
    @Override
    public String convertToDatabaseColumn(CertificateNumber attribute) {
        return attribute == null ? null : attribute.toString();
    }

    @Override
    public CertificateNumber convertToEntityAttribute(String dbData) {
        return dbData == null ? null : CertificateNumber.parse(dbData);
    }
}
