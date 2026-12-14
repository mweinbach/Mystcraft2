/*
 * ProjectE 1.19.2 port - the Klein Star ingredient of the Tome and Gem armour recipes.
 * Copyright (c) 2026 ProjectE 1.19.2 port contributors. MIT License, see licenses/PORT-LICENSE.txt.
 */
package moze_intel.projecte.gameObjs.customRecipes;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Arrays;
import java.util.List;
import moze_intel.projecte.PECore;
import moze_intel.projecte.config.ProjectEConfig;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A Klein Star that must be full when the {@code fullKleinStars} config is on, and any Klein Star of that kind when it is
 * off. Upstream wrote each such recipe twice in a Forge {@code forge:conditional} file, the first with a
 * {@code forge:partial_nbt} star under its {@code projecte:full_klein_stars} condition; Fabric's resource conditions have
 * no fallback, so the choice is made here instead. {@code full} is the partial NBT a full star carries.
 * <p>
 * Like upstream's condition, the config is read once, when the recipe loads from its data pack on the server.
 * {@code requireFull} keeps that choice and is sent to clients with the recipe, so a client whose own config differs
 * still matches and shows the stars the server accepts.
 */
public record FullKleinStarIngredient(Ingredient base, CompoundTag full, boolean requireFull) implements CustomIngredient {

	public static final Serializer SERIALIZER = new Serializer();

	@Override
	public boolean test(ItemStack stack) {
		return base.test(stack) && (!requireFull || NbtUtils.compareNbt(full, stack.getTag(), true));
	}

	@Override
	public List<ItemStack> getMatchingStacks() {
		return Arrays.stream(base.getItems()).map(stack -> {
			ItemStack copy = stack.copy();
			if (requireFull) {
				copy.getOrCreateTag().merge(full);
			}
			return copy;
		}).toList();
	}

	@Override
	public boolean requiresTesting() {
		return true;
	}

	@Override
	public CustomIngredientSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	public static final class Serializer implements CustomIngredientSerializer<FullKleinStarIngredient> {

		private static final ResourceLocation ID = PECore.rl("full_klein_star");

		private Serializer() {
		}

		@Override
		public ResourceLocation getIdentifier() {
			return ID;
		}

		@Override
		public FullKleinStarIngredient read(JsonObject json) {
			Ingredient base = Ingredient.fromJson(json.get("base"));
			try {
				return new FullKleinStarIngredient(base, TagParser.parseTag(GsonHelper.getAsString(json, "nbt")), ProjectEConfig.common.fullKleinStars.get());
			} catch (CommandSyntaxException e) {
				throw new JsonSyntaxException("Invalid full Klein Star NBT", e);
			}
		}

		@Override
		public void write(JsonObject json, FullKleinStarIngredient ingredient) {
			json.add("base", ingredient.base().toJson());
			json.addProperty("nbt", ingredient.full().toString());
		}

		@Override
		public FullKleinStarIngredient read(FriendlyByteBuf buffer) {
			return new FullKleinStarIngredient(Ingredient.fromNetwork(buffer), buffer.readNbt(), buffer.readBoolean());
		}

		@Override
		public void write(FriendlyByteBuf buffer, FullKleinStarIngredient ingredient) {
			ingredient.base().toNetwork(buffer);
			buffer.writeNbt(ingredient.full());
			buffer.writeBoolean(ingredient.requireFull());
		}
	}
}
