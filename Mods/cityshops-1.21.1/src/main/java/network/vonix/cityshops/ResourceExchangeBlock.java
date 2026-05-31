package network.vonix.cityshops;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * ResourceExchangeBlock — placed at Carpenter shops, Blacksmiths, Gem Exchanges, etc.
 *
 * Players right-click this block to see what the store buys and at what price.
 * They then use /cityshops sell <storeId> <itemId> [quantity] to complete a sale,
 * or use the sell-all shortcut /cityshops sellall <storeId> to automatically
 * exchange all matching items in their inventory.
 *
 * Admins configure the store's buy list using:
 *   /cityshops addbuying <storeId> <itemId> <pricePerUnitInCents>
 */
public class ResourceExchangeBlock extends Block implements EntityBlock {

    public ResourceExchangeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ResourceExchangeBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ResourceExchangeBlockEntity exchangeEntity) {
            exchangeEntity.showBuyList(player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
