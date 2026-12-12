package org.hr.domain.training;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Value;

import java.io.Serializable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Value Object (custom data type): numarul certificatului obtinut la finalul unei sesiuni de training,
 * formatul CERT-&lt;cod curs&gt;-&lt;id sesiune&gt;-&lt;id angajat&gt;, ex. CERT-JAVA-101-12-7.
 * Se stocheaza ca text in coloana {@code certificate_number} prin {@link CertificateNumberConverter} (@Convert).
 */
@Value
public class CertificateNumber implements Serializable {
    private static final Pattern FORMAT = Pattern.compile("CERT-(.+)-(\\d+)-(\\d+)");

    String courseCode;
    Long sessionId;
    Long employeeId;

    public static CertificateNumber of(String courseCode, Long sessionId, Long employeeId) {
        return new CertificateNumber(courseCode, sessionId, employeeId);
    }

    @JsonCreator
    public static CertificateNumber parse(String text) {
        Matcher m = text == null ? null : FORMAT.matcher(text);
        if (m == null || !m.matches())
            throw new IllegalArgumentException("Invalid certificate number: " + text);
        return new CertificateNumber(m.group(1), Long.valueOf(m.group(2)), Long.valueOf(m.group(3)));
    }

    @JsonValue
    @Override
    public String toString() {
        return "CERT-" + courseCode + "-" + sessionId + "-" + employeeId;
    }
}
