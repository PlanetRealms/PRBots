package gg.mylittleplanet.commons.json.adapter;

import com.google.common.reflect.TypeToken;
import com.google.gson.*;
import gg.mylittleplanet.commons.modifier.ModifiableAmount;
import gg.mylittleplanet.commons.modifier.SimpleModifier;

import java.lang.reflect.Type;
import java.util.List;

public class ModifiableAmountAdapter implements JsonSerializer<ModifiableAmount<?>>, JsonDeserializer<ModifiableAmount<?>> {

    private final Type modifierType = new TypeToken<List<SimpleModifier<Double>>>() {}.getType();

    @Override
    public JsonElement serialize(ModifiableAmount<?> src, Type type, JsonSerializationContext context) {
        final JsonObject jsonObject = new JsonObject();
        final String clazz = src.getClazz().getSimpleName();

        jsonObject.addProperty("type", clazz);
        jsonObject.addProperty("baseAmount", src.getBaseAmount());

        jsonObject.add("modifiers", context.serialize(src.getModifiers(), this.modifierType));

        return jsonObject;
    }

    @Override
    public ModifiableAmount<?> deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        final JsonObject jsonObject = json.getAsJsonObject();

        final String className = jsonObject.get("type").getAsString();
        final JsonElement element = jsonObject.get("baseAmount");
        final Number value = switch (className) {
            case "Byte" -> element.getAsByte();
            case "Short" -> element.getAsShort();
            case "Integer" -> element.getAsInt();
            case "Long" -> element.getAsLong();
            case "Float" -> element.getAsFloat();
            case "Double" -> element.getAsDouble();
            default -> throw new IllegalStateException("Unexpected value: " + className);
        };

        final ModifiableAmount<?> modifiableAmount = new ModifiableAmount<>(value);
        final List<SimpleModifier<Double>> modifiers = context.deserialize(jsonObject.get("modifiers"), this.modifierType); // TODO add support for more modifiers?
        modifiers.forEach(modifiableAmount::addModifier);

        return modifiableAmount;
    }
}