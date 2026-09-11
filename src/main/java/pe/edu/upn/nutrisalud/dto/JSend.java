package pe.edu.upn.nutrisalud.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record JSend<T>(String status, T data, String message) {
    public record Message(String message) {}
    public static <T> JSend<T> success(T data) {
        return new JSend<>("success", data, null);
    }
    public static <T> JSend<T> fail(T data) {
        return new JSend<>("fail", data, null);
    }
    public static JSend<Message> failMessage(String message) {
        return fail(new Message(message));
    }
    public static JSend<Void> error() {
        return new JSend<>("error", null, "Ocurrió un error interno");
    }
}
