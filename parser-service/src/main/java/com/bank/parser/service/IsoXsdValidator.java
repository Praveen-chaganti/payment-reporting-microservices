package com.bank.parser.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import java.io.InputStream;

@Service
public class IsoXsdValidator {
    public boolean validate(InputStream xml, String schemaName) {
        try {
            var factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            try (InputStream xsd = new ClassPathResource("xsd/" + schemaName).getInputStream()) {
                var schema = factory.newSchema(new StreamSource(xsd));
                var validator = schema.newValidator();
                validator.validate(new StreamSource(xml));
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
