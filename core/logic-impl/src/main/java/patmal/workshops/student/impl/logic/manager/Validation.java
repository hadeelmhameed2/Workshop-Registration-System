package patmal.workshops.student.impl.logic.manager;

import org.apache.commons.validator.routines.EmailValidator;
import org.apache.logging.log4j.Logger;

/**
 * The checks shared by the managers. Every rejection is logged at WARN level, with the logger of
 * the manager that rejects, before the exception is thrown.
 * <p>
 * Static helpers only: this class holds no data and is not a bean.
 */
final class Validation {

    private static final EmailValidator EMAIL_VALIDATOR = EmailValidator.getInstance();

    private Validation() {
    }

    /**
     * Like {@link java.util.Objects#requireNonNull(Object, String)}, but the rejection is
     * logged at WARN level as well.
     */
    static void requireNonNull(Logger logger, Object value, String message) {
        if (value == null) {
            logger.warn("Rejected: {}", message);
            throw new NullPointerException(message);
        }
    }

    /**
     * Rejects an e-mail address that is not valid (including null) with an IllegalArgumentException.
     *
     * @param email the address to check
     * @param owner who the address is for, used in the message
     */
    static void requireValidEmail(Logger logger, String email, String owner) {
        if (!EMAIL_VALIDATOR.isValid(email)) {
            throw rejected(logger, "Invalid email address '" + email + "' for " + owner);
        }
    }

    /**
     * Logs a rejected operation at WARN level and returns the exception that rejects it,
     * for the caller to throw.
     */
    static IllegalArgumentException rejected(Logger logger, String message) {
        logger.warn("Rejected: {}", message);
        return new IllegalArgumentException(message);
    }
}
