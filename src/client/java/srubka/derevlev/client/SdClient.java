package srubka.derevlev.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public class SdClient implements ClientModInitializer {
    private static final int MAX_LOGS = 64;
    private static final double REACH_SQ = 4.5 * 4.5;

    private final Queue<BlockPos> queue = new ArrayDeque<>();
    private final Set<BlockPos> visited = new HashSet<>();
    private BlockPos currentTarget = null;
    private boolean breaking = false;

    @Override
    public void onInitializeClient() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClientSide() || player.isShiftKeyDown()) {
                return;
            }
            if (!state.is(BlockTags.LOGS) || !player.getMainHandItem().is(ItemTags.AXES)) {
                return;
            }
            if (currentTarget == null && queue.isEmpty()) {
                visited.clear();
                visited.add(pos);
                enqueueNeighbors(world, pos);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null || client.gameMode == null) {
                reset();
                return;
            }
            if (client.player.isShiftKeyDown() || !client.player.getMainHandItem().is(ItemTags.AXES)) {
                reset();
                return;
            }

            if (currentTarget != null) {
                if (!client.level.getBlockState(currentTarget).is(BlockTags.LOGS)) {
                    enqueueNeighbors(client.level, currentTarget);
                    currentTarget = null;
                    breaking = false;
                } else if (client.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(currentTarget)) > REACH_SQ) {
                    currentTarget = null;
                    breaking = false;
                }
            }

            while (currentTarget == null && !queue.isEmpty()) {
                BlockPos next = queue.poll();
                if (client.level.getBlockState(next).is(BlockTags.LOGS)
                        && client.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(next)) <= REACH_SQ) {
                    currentTarget = next;
                }
            }

            if (currentTarget != null) {
                if (!breaking) {
                    client.gameMode.startDestroyBlock(currentTarget, Direction.UP);
                    breaking = true;
                } else {
                    client.gameMode.continueDestroyBlock(currentTarget, Direction.UP);
                }
                client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            } else {
                breaking = false;
            }
        });
    }

    private void enqueueNeighbors(Level world, BlockPos center) {
        for (BlockPos offset : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 1, 1))) {
            BlockPos neighbor = offset.immutable();
            if (visited.size() < MAX_LOGS
                    && !visited.contains(neighbor)
                    && world.getBlockState(neighbor).is(BlockTags.LOGS)) {
                visited.add(neighbor);
                queue.add(neighbor);
            }
        }
    }

    private void reset() {
        queue.clear();
        visited.clear();
        currentTarget = null;
        breaking = false;
    }
}
