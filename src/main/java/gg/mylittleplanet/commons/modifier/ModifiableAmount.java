package gg.mylittleplanet.commons.modifier;

import gg.mylittleplanet.commons.utils.NumberUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

@Getter
@ToString
@RequiredArgsConstructor
public class ModifiableAmount<T extends Number> {
    private final @NotNull Class<T> clazz;
    private final @NotNull T baseAmount;
    private @NotNull T additionalAmount;
    private double multiplier;

    public ModifiableAmount(final @NotNull T baseAmount) {
        this.clazz = (Class<T>) baseAmount.getClass();
        this.baseAmount = baseAmount;
        this.additionalAmount = NumberUtils.getGeneric(0, clazz);
        this.multiplier = 1;
    }

    public void addAdditionalAmount(final @NotNull Number amount) {
        this.additionalAmount = NumberUtils.getGeneric(
                Math.max(0, amount.doubleValue() + this.additionalAmount.doubleValue()),
                clazz
        );
    }

    public void addMultiplier(final @NotNull Number multiplier) {
        this.multiplier = Math.max(0, multiplier.doubleValue() + this.multiplier);
    }

    public void removeMultiplier(final @NotNull Number multiplier) {
        this.multiplier = Math.max(0, this.multiplier - multiplier.doubleValue());
    }

    public @NotNull Number getFinalAmount() {
        return NumberUtils.getGeneric((this.baseAmount.doubleValue() + this.additionalAmount.doubleValue()) * this.multiplier, this.additionalAmount.getClass());
    }

    public @NotNull Number getFinalAmount(@NotNull T baseAmount) {
        return NumberUtils.getGeneric((baseAmount.doubleValue() + this.additionalAmount.doubleValue()) * this.multiplier, this.additionalAmount.getClass());
    }
}
