package srubka.derevlev;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public class Sd implements ModInitializer {
    private static final int MAX_LOGS = 128;

    @Override
    public void onInitialize() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide() || player.isCreative() || player.isShiftKeyDown()) {
                return;
            }
            if (!state.is(BlockTags.LOGS)) {
                return;
            }

            ItemStack tool = player.getMainHandItem();
            if (!tool.is(ItemTags.AXES)) {
                return;
            }

            fellTree(world, player, pos, tool);
        });
    }

    private void fellTree(Level world, Player player, BlockPos origin, ItemStack tool) {
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> logsToBreak = new ArrayList<>();
        boolean hasLeaves = false;

        visited.add(origin);

        for (BlockPos offset : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 1, 1))) {
            BlockPos neighbor = offset.immutable();
            BlockState neighborState = world.getBlockState(neighbor);
            if (neighborState.is(BlockTags.LEAVES)) {
                hasLeaves = true;
            } else if (!visited.contains(neighbor) && neighborState.is(BlockTags.LOGS)) {
                visited.add(neighbor);
                queue.add(neighbor);
                logsToBreak.add(neighbor);
            }
        }

        while (!queue.isEmpty() && logsToBreak.size() < MAX_LOGS) {
            BlockPos current = queue.poll();

            for (BlockPos offset : BlockPos.betweenClosed(current.offset(-1, 0, -1), current.offset(1, 1, 1))) {
                BlockPos next = offset.immutable();
                BlockState nextState = world.getBlockState(next);
                if (nextState.is(BlockTags.LEAVES)) {
                    hasLeaves = true;
                } else if (!visited.contains(next) && nextState.is(BlockTags.LOGS)) {
                    visited.add(next);
                    queue.add(next);
                    logsToBreak.add(next);
                }
            }
        }

        if (!hasLeaves) {
            return;
        }

        for (BlockPos logPos : logsToBreak) {
            if (tool.isEmpty()) {
                break;
            }
            if (world.getBlockState(logPos).is(BlockTags.LOGS)) {
                world.destroyBlock(logPos, true, player);
                tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            }
        }
    }
}
