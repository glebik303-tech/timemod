package com.krator.timemod.item;

import com.krator.timemod.world.PortalBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import javax.annotation.Nullable;

import java.util.List;

/** Палочка Кратор: ПКМ — из-под земли вырастает портал в Измерение Времени. */
public class KratorWandItem extends Item {
    public KratorWandItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);

        if (level instanceof ServerLevel server) {
            Direction facing = player.getDirection();
            BlockPos start = player.blockPosition().relative(facing, 4);
            BlockPos ground = null;
            for (int y = start.getY() + 4; y >= level.getMinBuildHeight(); y--) {
                BlockPos p = new BlockPos(start.getX(), y, start.getZ());
                BlockState s = level.getBlockState(p);
                if (!s.getCollisionShape(level, p).isEmpty() || !s.getFluidState().isEmpty()) {
                    ground = p.above();
                    break;
                }
            }
            if (ground == null) return InteractionResultHolder.fail(stack);

            // портал растянут перпендикулярно взгляду игрока
            Direction.Axis axis = facing.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
            PortalBuilder.startEmerging(server, ground, axis);

            player.getCooldowns().addCooldown(this, 120);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.krator.wand.1"));
        tip.add(Component.translatable("tooltip.krator.wand.2"));
    }
}
