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

        jsonObject.addProperty("baseAmount", src.getBaseAmount());
        jsonObject.add("modifiers", context.serialize(src.getModifiers(), this.modifierType));

        return jsonObject;
    }

    @Override
    public ModifiableAmount<?> deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        final JsonObject jsonObject = json.getAsJsonObject();

        final Number value = jsonObject.get("baseAmount").getAsNumber();

        final ModifiableAmount<?> modifiableAmount = new ModifiableAmount<>(value);
        final List<SimpleModifier<Double>> modifiers = context.deserialize(jsonObject.get("modifiers"), this.modifierType); // TODO add support for more modifiers?
        modifiers.forEach(modifiableAmount::addModifier);

        return modifiableAmount;
    }
}