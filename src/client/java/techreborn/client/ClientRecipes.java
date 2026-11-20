package techreborn.client;

import net.minecraft.world.item.crafting.RecipeMap;

/**
 * The recipes the server sent to this client (Reborn Core sends Tech Reborn's recipe types), for JEI.
 * Fabric's synchronized recipes upstream.
 */
public final class ClientRecipes {
	private static RecipeMap recipes = RecipeMap.EMPTY;

	private ClientRecipes() {
	}

	public static RecipeMap get() {
		return recipes;
	}

	static void set(RecipeMap recipeMap) {
		recipes = recipeMap;
	}
}
