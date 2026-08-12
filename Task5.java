import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

public class Task5 {

    public static class DocumentValidator {

        private static final Logger log =
                LoggerFactory.getLogger(DocumentValidator.class);

        public ValidationResult validate(Document doc) {
            try {
                if (doc == null) {
                    // FIX: Use IllegalArgumentException for an expected validation
                    // failure instead of a generic RuntimeException.
                    throw new IllegalArgumentException("Document is null");
                }

                String content = doc.extractContent();

                if (content.isEmpty()) {
                    // FIX: Empty content is an expected validation failure, so use
                    // the same specific exception type.
                    throw new IllegalArgumentException("Empty content");
                }

                return runValidationRules(content);

            } catch (IllegalArgumentException e) {
                // FIX: Expected validation failures should not flood logs with
                // stack traces. Log them at warning level without the exception
                // stack trace.
                log.warn("Document validation failed: {}", e.getMessage());
                throw e;

            } catch (RuntimeException e) {
                // FIX: Unexpected runtime failures must be logged and propagated
                // instead of being swallowed.
                log.error("Unexpected error while validating document", e);
                throw e;
            }
        }

        public void validateBatch(List<Document> docs) {
            for (Document doc : docs) {
                try {
                    ValidationResult r = validate(doc);

                    // FIX: validate() now either returns a result or throws;
                    // therefore the result can be safely checked here.
                    if (r.isValid()) {
                        saveResult(r);
                    }

                } catch (IllegalArgumentException e) {
                    // FIX: Expected validation failures are handled explicitly
                    // instead of being silently swallowed.
                    log.warn("Skipping invalid document: {}", e.getMessage());

                } catch (RuntimeException e) {
                    // FIX: Unexpected failures are logged with the stack trace,
                    // making production problems diagnosable.
                    log.error("Unexpected error while processing document", e);
                }
            }
        }

        private ValidationResult runValidationRules(String content) {
            // Existing implementation.
            return null;
        }

        private void saveResult(ValidationResult result) {
            // Existing implementation.
        }
    }

  
}
