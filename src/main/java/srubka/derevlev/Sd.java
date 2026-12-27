package srubka.derevlev;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Sd implements ModInitializer {
	public static final String MOD_ID = "sd";

package com.example.treefeller;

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
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public class TreeFellerMod implements ModInitializer {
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

        for (BlockPos offset : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 1, 1))) {
            BlockPos neighbor = offset.immutable();
            if (!neighbor.equals(origin) && world.getBlockState(neighbor).is(BlockTags.LOGS)) {
                queue.add(neighbor);
                visited.add(neighbor);
            }
        }

        while (!queue.isEmpty() && visited.size() < MAX_LOGS) {
            if (tool.isEmpty()) {
                break;
            }

            BlockPos current = queue.poll();
            BlockState currentState = world.getBlockState(current);

            if (currentState.is(BlockTags.LOGS)) {
                world.destroyBlock(current, true, player);
                tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);

                for (BlockPos offset : BlockPos.betweenClosed(current.offset(-1, 0, -1), current.offset(1, 1, 1))) {
                    BlockPos next = offset.immutable();
                    if (!visited.contains(next) && world.getBlockState(next).is(BlockTags.LOGS)) {
                        visited.add(next);
                        queue.add(next);
                    }
                }
            }
        }
    }
}
