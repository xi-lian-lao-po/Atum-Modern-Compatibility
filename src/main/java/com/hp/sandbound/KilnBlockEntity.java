package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.*;
import net.minecraftforge.common.Tags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SpongeBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.ItemTags;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

public final class KilnBlockEntity extends SidedStorage implements WorldlyContainer {

    private static final int[] SLOTS_TOP = {0, 1, 2, 3};
    private static final int[] SLOTS_BOTTOM = {5, 6, 7, 8};
    private static final int[] SLOTS_SIDES = {4};

    private NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);

    private int burnTime;
    private int burnDuration;
    private int cookTime;
    private int cookTimeTotal;

    @Nullable
    private BlockPos primaryPos;

    private final Map<ResourceLocation, Integer> recipesUsed = new HashMap<>();

    private final ContainerData kilnData = new ContainerData() {

        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> KilnBlockEntity.this.burnTime;
                case 1 -> KilnBlockEntity.this.burnDuration;
                case 2 -> KilnBlockEntity.this.cookTime;
                case 3 -> KilnBlockEntity.this.cookTimeTotal;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> KilnBlockEntity.this.burnTime = value;
                case 1 -> KilnBlockEntity.this.burnDuration = value;
                case 2 -> KilnBlockEntity.this.cookTime = value;
                case 3 -> KilnBlockEntity.this.cookTimeTotal = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public KilnBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.atum.kiln");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        KilnBlockEntity primary = this.getPrimary();
        return new KilnMenu(containerId, inventory, primary == null ? this : primary);
    }

    public ContainerData getDataAccess() {
        KilnBlockEntity primary = this.getPrimary();
        return primary == null || primary == this ? this.kilnData : primary.kilnData;
    }

    public void setPrimaryPos(@Nullable BlockPos primaryPos) {
        this.primaryPos = primaryPos;
        this.resetSides();
        this.setChanged();
    }

    @Nullable
    public BlockPos getPrimaryPos() {
        return this.primaryPos;
    }

    public boolean isPrimary() {
        return this.getBlockPos().equals(this.primaryPos);
    }

    @Nullable
    public KilnBlockEntity getPrimary() {
        if (this.isPrimary()) {
            return this;
        }
        if (this.level != null && this.primaryPos != null
                && this.level.getBlockEntity(this.primaryPos) instanceof KilnBlockEntity primary && primary.isPrimary()) {
            return primary;
        }
        return null;
    }

    private KilnBlockEntity storageOwner() {
        KilnBlockEntity primary = this.getPrimary();
        return primary == null ? this : primary;
    }

    private int getOutputSlot(ItemStack result) {
        KilnBlockEntity owner = this.storageOwner();
        for (int slot = 5; slot <= 8; slot++) {
            ItemStack output = owner.items.get(slot);
            if (output.isEmpty()) {
                return slot;
            }
            if (ItemStack.isSameItemSameTags(output, result)
                    && output.getCount() + result.getCount() <= Math.min(owner.getMaxStackSize(), output.getMaxStackSize())) {
                return slot;
            }
        }
        return -1;
    }

    @Nullable
    private final RecipeManager.CachedCheck<net.minecraft.world.Container, KilnRecipe> kilnRecipes =
            RecipeManager.createCheck(KilnRecipe.TYPE);
    private final RecipeManager.CachedCheck<net.minecraft.world.Container, SmeltingRecipe> furnaceRecipes =
            RecipeManager.createCheck(RecipeType.SMELTING);

    private RecipeMatch findRecipe(ItemStack input) {
        if (level == null || input.isEmpty()) return null;
        var single = new net.minecraft.world.SimpleContainer(input);
        AbstractCookingRecipe holder = kilnRecipes.getRecipeFor(single, level).orElse(null);
        boolean fallback = holder == null;
        if (fallback && isAllowedVanillaInput(input)) holder = furnaceRecipes.getRecipeFor(single, level).orElse(null);
        if (holder == null) return null;
        var recipe = holder;
        var result = recipe.assemble(single, level.registryAccess());
        if (result.isEmpty() || fallback && !isAllowedVanillaInput(result)) return null;
        return new RecipeMatch(holder.getId(), result, recipe.getExperience(), Math.max(1, recipe.getCookingTime()));
    }

    private boolean isAllowedVanillaInput(ItemStack stack) {
        Item item = stack.getItem();
        Block block = Block.byItem(item);
        if (item.isFireResistant() || block instanceof DropExperienceBlock
                || block instanceof SpongeBlock) {
            return false;
        }
        if (stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.WOODEN_SLABS)
                || stack.is(ItemTags.WOODEN_STAIRS) || stack.is(ItemTags.WOODEN_PRESSURE_PLATES)
                || stack.is(ItemTags.WOODEN_TRAPDOORS) || stack.is(ItemTags.WOOL)
                || stack.is(ItemTags.BANNERS) || stack.is(ItemTags.BOATS) || stack.is(ItemTags.CHEST_BOATS)
                || stack.is(ItemTags.SAPLINGS) || stack.is(ItemTags.SIGNS)) {
            return false;
        }
        return !(stack.is(Tags.Items.ORES_COAL) || stack.is(Tags.Items.STORAGE_BLOCKS_COAL)
                || stack.is(Tags.Items.RODS_WOODEN) || stack.is(Tags.Items.ORES)
                || stack.is(Tags.Items.INGOTS) && !stack.is(net.minecraft.world.item.Items.BRICK)
                || stack.is(Tags.Items.NUGGETS) || stack.is(Tags.Items.GEMS) || stack.is(Tags.Items.DUSTS)
                || stack.is(Tags.Items.DYES) || stack.is(Tags.Items.SLIMEBALLS) || stack.is(Tags.Items.LEATHER));
    }

    private boolean canSmelt(int inputSlot) {
        KilnBlockEntity owner = this.storageOwner();
        ItemStack input = owner.items.get(inputSlot);
        if (input.isEmpty()) {
            return false;
        }
        RecipeMatch recipe = owner.findRecipe(input);
        return recipe != null && owner.getOutputSlot(recipe.result()) >= 0;
    }

    private boolean smeltItem(int inputSlot) {
        KilnBlockEntity owner = this.storageOwner();
        ItemStack input = owner.items.get(inputSlot);
        RecipeMatch recipe = owner.findRecipe(input);
        if (recipe == null) {
            return false;
        }
        int outputSlot = owner.getOutputSlot(recipe.result());
        if (outputSlot < 0) {
            return false;
        }

        ItemStack output = owner.items.get(outputSlot);
        if (output.isEmpty()) {
            owner.items.set(outputSlot, recipe.result().copy());
        } else {
            output.grow(recipe.result().getCount());
        }
        input.shrink(1);
        owner.recipesUsed.merge(recipe.id(), 1, Integer::sum);
        owner.setChanged();
        return true;
    }

    @Nullable
    private RecipeMatch firstRecipe() {
        KilnBlockEntity owner = this.storageOwner();
        for (int slot = 0; slot < 4; slot++) {
            RecipeMatch recipe = owner.findRecipe(owner.items.get(slot));
            if (recipe != null && owner.getOutputSlot(recipe.result()) >= 0) {
                return recipe;
            }
        }
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, KilnBlockEntity kiln) {
        KilnBlockEntity owner = kiln.getPrimary();
        if (owner == null || owner != kiln) {
            return;
        }

        boolean wasBurning = owner.isBurning();
        if (owner.burnTime > 0) {
            owner.burnTime--;
        }

        RecipeMatch firstRecipe = owner.firstRecipe();
        boolean canSmeltAny = firstRecipe != null;

        ItemStack fuel = owner.items.get(4);
        if (owner.burnTime <= 0 && canSmeltAny && !fuel.isEmpty()) {
            int fuelTime = net.minecraftforge.common.ForgeHooks.getBurnTime(fuel, null);
            if (fuelTime > 0) {
                owner.burnTime = fuelTime;
                owner.burnDuration = fuelTime;
                ItemStack remaining = fuel.getCraftingRemainingItem();
                fuel.shrink(1);
                owner.items.set(4, fuel.isEmpty() ? remaining : fuel);
                owner.setChanged();
            }
        }

        if (owner.isBurning() && canSmeltAny) {
            if (owner.cookTimeTotal <= 0 && firstRecipe != null) {
                owner.cookTimeTotal = firstRecipe.cookingTime();
            }
            owner.cookTime++;
            if (owner.cookTimeTotal > 0 && owner.cookTime >= owner.cookTimeTotal) {
                owner.cookTime = 0;
                owner.cookTimeTotal = 0;
                for (int slot = 0; slot < 4; slot++) {
                    owner.smeltItem(slot);
                }
                owner.setChanged();
            }
        } else if (!owner.isBurning() || !canSmeltAny) {
            owner.cookTime = Math.max(0, owner.cookTime - 2);
            if (!canSmeltAny) {
                owner.cookTimeTotal = 0;
            }
        }

        if (wasBurning != owner.isBurning()) {
            KilnBlock.updateLitState(level, pos, owner.isBurning());
            owner.setChanged();
        }
    }

    public boolean isBurning() {
        KilnBlockEntity owner = this.storageOwner();
        return owner.burnTime > 0;
    }

    public int getBurnTime() {
        return this.storageOwner().burnTime;
    }

    public int getBurnDuration() {
        return this.storageOwner().burnDuration;
    }

    public void popExperience(ServerPlayer player) {
        KilnBlockEntity owner = this.storageOwner();
        if (!(owner.level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (Map.Entry<ResourceLocation, Integer> entry : owner.recipesUsed.entrySet()) {
            serverLevel.getRecipeManager().byKey(entry.getKey()).ifPresent(recipe -> {
                if (recipe instanceof AbstractCookingRecipe cookingRecipe) {
                    float totalExperience = entry.getValue() * cookingRecipe.getExperience();
                    int wholeExperience = Mth.floor(totalExperience);
                    if (Mth.frac(totalExperience) > 0.0F && Math.random() < Mth.frac(totalExperience)) {
                        wholeExperience++;
                    }
                    ExperienceOrb.award(serverLevel, player.position(), wholeExperience);
                }
            });
        }
        owner.recipesUsed.clear();
        owner.setChanged();
    }

    public int getCookTime() {
        return this.storageOwner().cookTime;
    }

    public int getCookTimeTotal() {
        return this.storageOwner().cookTimeTotal;
    }

    public static boolean isValidItemForSlot(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot >= 5) {
            return false;
        }
        if (slot == 4) {
            return net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.isFuel(stack)
                    || stack.is(Items.BUCKET);
        }
        return slot >= 0 && slot <= 3;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return 9;
    }

    @Override
    public boolean isEmpty() {
        KilnBlockEntity owner = this.storageOwner();
        for (ItemStack item : owner.items) {
            if (!item.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.storageOwner().items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        KilnBlockEntity owner = this.storageOwner();
        ItemStack result = ContainerHelper.removeItem(owner.items, slot, amount);
        if (!result.isEmpty()) {
            owner.setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        KilnBlockEntity owner = this.storageOwner();
        ItemStack result = ContainerHelper.takeItem(owner.items, slot);
        if (!result.isEmpty()) {
            owner.setChanged();
        }
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        KilnBlockEntity owner = this.storageOwner();
        if (slot >= 0 && slot <= 8) {
            owner.items.set(slot, stack.copy());
            if (owner.items.get(slot).getCount() > owner.getMaxStackSize()) {
                owner.items.get(slot).setCount(owner.getMaxStackSize());
            }
            if (slot <= 3) {
                owner.cookTimeTotal = 0;
            }
            owner.setChanged();
        }
    }

    @Override
    public void setChanged() {
        KilnBlockEntity owner = this.getPrimary();
        if (owner != null && owner != this) {
            owner.setChanged();
            return;
        }
        super.setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return getPrimary() != null && isValidItemForSlot(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        KilnBlockEntity owner = this.storageOwner();
        if (owner != this) {
            return owner.getSlotsForFace(side);
        }
        return side == Direction.DOWN ? SLOTS_BOTTOM : side == Direction.UP ? SLOTS_TOP : SLOTS_SIDES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack) && !(side == Direction.DOWN && slot >= 5);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return getPrimary() != null && slot >= 5;
    }

    @Override
    public void clearContent() {
        KilnBlockEntity owner = this.storageOwner();
        owner.items.clear();
        owner.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        KilnBlockEntity owner = this.storageOwner();
        return owner.isPrimary() && owner.level != null && owner.level.getBlockEntity(owner.getBlockPos()) == owner
                && player.level() == owner.level
                && player.distanceToSqr(owner.getBlockPos().getX() + 0.5D,
                owner.getBlockPos().getY() + 0.5D, owner.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.burnTime = tag.getInt("BurnTime");
        this.burnDuration = tag.getInt("BurnDuration");
        this.cookTime = tag.getInt("CookTime");
        this.cookTimeTotal = tag.getInt("CookTimeTotal");
        if (this.burnDuration <= 0) {
            this.burnDuration = net.minecraftforge.common.ForgeHooks.getBurnTime(this.items.get(4), null);
        }
        if (tag.getBoolean("has_primary")) {
            this.primaryPos = new BlockPos(tag.getInt("px"), tag.getInt("py"), tag.getInt("pz"));
        }
        CompoundTag usedRecipes = tag.getCompound("RecipesUsed");
        this.recipesUsed.clear();
        for (String key : usedRecipes.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                this.recipesUsed.put(id, usedRecipes.getInt(key));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("BurnTime", this.burnTime);
        tag.putInt("BurnDuration", this.burnDuration);
        tag.putInt("CookTime", this.cookTime);
        tag.putInt("CookTimeTotal", this.cookTimeTotal);
        tag.putBoolean("has_primary", this.primaryPos != null);
        if (this.primaryPos != null) {
            tag.putInt("px", this.primaryPos.getX());
            tag.putInt("py", this.primaryPos.getY());
            tag.putInt("pz", this.primaryPos.getZ());
        }
        CompoundTag usedRecipes = new CompoundTag();
        this.recipesUsed.forEach((id, count) -> usedRecipes.putInt(id.toString(), count));
        tag.put("RecipesUsed", usedRecipes);
    }

    private record RecipeMatch(ResourceLocation id, ItemStack result, float experience, int cookingTime) {
    }
}
