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
    private static final int LEAVES_SEARCH_RADIUS = 2;
    private static final int LEAVES_SEARCH_HEIGHT = 3;

    @Override
    public void onInitialize() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide() || player.isCreative() || player.isSpectator() || player.isShiftKeyDown()) {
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

        visited.add(origin);

        // Собираем соседние брёвна вокруг origin
        for (BlockPos offset : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 1, 1))) {
            BlockPos neighbor = offset.immutable();
            if (visited.contains(neighbor)) {
                continue;
            }
            BlockState neighborState = world.getBlockState(neighbor);
            if (neighborState.is(BlockTags.LOGS)) {
                visited.add(neighbor);
                queue.add(neighbor);
                logsToBreak.add(neighbor);
            }
        }

        // BFS по стволу
        while (!queue.isEmpty() && logsToBreak.size() < MAX_LOGS) {
            BlockPos current = queue.poll();

            for (BlockPos offset : BlockPos.betweenClosed(current.offset(-1, 0, -1), current.offset(1, 1, 1))) {
                BlockPos next = offset.immutable();
                if (visited.contains(next)) {
                    continue;
                }
                BlockState nextState = world.getBlockState(next);
                if (nextState.is(BlockTags.LOGS)) {
                    visited.add(next);
                    queue.add(next);
                    logsToBreak.add(next);
                }
            }
        }

        // Проверяем наличие листвы рядом с любым из брёвен
        boolean hasLeaves = false;
        for (BlockPos logPos : logsToBreak) {
            if (hasLeavesNear(world, logPos)) {
                hasLeaves = true;
                break;
            }
        }

        if (!hasLeaves) {
            return;
        }

        // Ломаем брёвна
        for (BlockPos logPos : logsToBreak) {
            if (tool.isEmpty()) {
                break;
            }
            if (world.getBlockState(logPos).is(BlockTags.LOGS)) {
                world.destroyBlock(logPos, true, player);
                if (tool.isDamageableItem()) {
                    tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                }
            }
        }
    }

    private boolean hasLeavesNear(Level world, BlockPos pos) {
        for (BlockPos offset : BlockPos.betweenClosed(
                pos.offset(-LEAVES_SEARCH_RADIUS, 0, -LEAVES_SEARCH_RADIUS),
                pos.offset(LEAVES_SEARCH_RADIUS, LEAVES_SEARCH_HEIGHT, LEAVES_SEARCH_RADIUS))) {
            if (world.getBlockState(offset).is(BlockTags.LEAVES)) {
                return true;
            }
        }
        return false;
    }
}
