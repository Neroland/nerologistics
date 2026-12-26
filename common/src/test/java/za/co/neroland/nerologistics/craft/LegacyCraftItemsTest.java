package za.co.neroland.nerologistics.craft;

//? if <1.20.5 {
/*import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import za.co.neroland.nerologistics.storage.ItemKey;

/^* Crafting rules on real items; the older lines are where a plain JVM has them ready. ^/
class LegacyCraftItemsTest {
    private static ItemKey ore;
    private static ItemKey lava;
    private static ItemKey bucket;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ore = ItemKey.of(new ItemStack(Items.RAW_IRON));
        lava = ItemKey.of(new ItemStack(Items.LAVA_BUCKET));
        bucket = ItemKey.of(new ItemStack(Items.BUCKET));
    }

    @Test
    void theBucketOfBurntLavaMakesRoomForTheNextRun() {
        assertEquals(Set.of(bucket), MachineFeeder.leftovers(Set.of(ore, lava)));

        FurnaceBlockEntity furnace = new FurnaceBlockEntity(BlockPos.ZERO, Blocks.FURNACE.defaultBlockState());
        furnace.setItem(1, new ItemStack(Items.BUCKET));
        assertEquals(1, MachineFeeder.collect(furnace, bucket, 16, false));
        assertTrue(furnace.getItem(1).isEmpty());
    }

    @Test
    void anItemFullOfDataDoesNotGoOnACard() {
        assertTrue(PatternItems.allowed(RegistryAccess.EMPTY, ItemStack.EMPTY));
        assertTrue(PatternItems.allowed(RegistryAccess.EMPTY, new ItemStack(Items.SHULKER_BOX)));

        ItemStack full = new ItemStack(Items.SHULKER_BOX);
        ListTag items = new ListTag();
        for (int slot = 0; slot < 27; slot++) {
            CompoundTag held = new ItemStack(Items.DIAMOND_BLOCK, 64).save(new CompoundTag());
            held.putByte("Slot", (byte) slot);
            items.add(held);
        }
        CompoundTag block = new CompoundTag();
        block.put("Items", items);
        full.getOrCreateTag().put("BlockEntityTag", block);
        assertFalse(PatternItems.allowed(RegistryAccess.EMPTY, full));
    }
}
*///?}
