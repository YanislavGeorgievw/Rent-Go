package bg.rentgo.ai.damage;

import java.util.List;

/** Намира възможни щети на снимка. */
public interface DamageDetector {

    record Finding(String part, String description) {
    }

    boolean isEnabled();

    List<Finding> detect(byte[] image);
}
