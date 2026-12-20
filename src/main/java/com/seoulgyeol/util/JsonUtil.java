package com.seoulgyeol.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Gson 공용 설정. LocalDate / LocalDateTime 을 ISO 문자열로 주고받는다. (한글은 이스케이프하지 않는다) */
public final class JsonUtil {
    public static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new DateAdapter())
            .registerTypeAdapter(LocalDateTime.class, new DateTimeAdapter())
            .disableHtmlEscaping()
            .create();

    private JsonUtil() {
    }

    private static class DateAdapter implements JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
        @Override
        public JsonElement serialize(LocalDate src, Type t, JsonSerializationContext c) {
            return new JsonPrimitive(src.toString());
        }

        @Override
        public LocalDate deserialize(JsonElement json, Type t, JsonDeserializationContext c) {
            try {
                return LocalDate.parse(json.getAsString());
            } catch (RuntimeException e) {
                throw new JsonParseException("날짜 형식이 올바르지 않습니다: " + json, e);
            }
        }
    }

    private static class DateTimeAdapter implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
        @Override
        public JsonElement serialize(LocalDateTime src, Type t, JsonSerializationContext c) {
            return new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }

        @Override
        public LocalDateTime deserialize(JsonElement json, Type t, JsonDeserializationContext c) {
            try {
                return LocalDateTime.parse(json.getAsString());
            } catch (RuntimeException e) {
                throw new JsonParseException("날짜/시간 형식이 올바르지 않습니다: " + json, e);
            }
        }
    }
}
