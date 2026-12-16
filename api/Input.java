import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.http.Context;

/**
 * Reads and checks a JSON request body.
 * The checks match the ones the console menus in Main.java apply to typed input,
 * plus the column lengths of the database tables.
 */
public class Input {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final JsonNode body;

    private Input(JsonNode body) {
        this.body = body;
    }

    public static Input of(Context ctx) {
        return parse(ctx.body());
    }

    public static Input parse(String json) {
        try {
            JsonNode node = MAPPER.readTree(json);
            if (node == null || !node.isObject()) {
                throw new ApiException(400, "Request body must be a JSON object.");
            }
            return new Input(node);
        } catch (JsonProcessingException e) {
            throw new ApiException(400, "Request body is not valid JSON.");
        }
    }

    public boolean has(String field) {
        return body.hasNonNull(field);
    }

    /** Required, non-empty, trimmed text. */
    public String text(String field, String label, int maxLength) {
        JsonNode value = body.get(field);
        String text = value != null && value.isTextual() ? value.asText().trim() : "";
        if (text.isEmpty()) {
            throw new ApiException(400, label + " cannot be empty.");
        }
        if (text.length() > maxLength) {
            throw new ApiException(400, label + " cannot be longer than " + maxLength + " characters.");
        }
        return text;
    }

    public int wholeNumber(String field, String label, int min, int max) {
        JsonNode value = body.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()
                || value.intValue() < min || value.intValue() > max) {
            throw new ApiException(400, label + " must be a whole number between " + min + " and " + max + ".");
        }
        return value.intValue();
    }

    public double amount(String field, String label, double max) {
        JsonNode value = body.get(field);
        if (value == null || !value.isNumber() || !(value.doubleValue() >= 0 && value.doubleValue() <= max)) {
            throw new ApiException(400, label + " must be between 0 and " + (long) max + ".");
        }
        return value.doubleValue();
    }
}
