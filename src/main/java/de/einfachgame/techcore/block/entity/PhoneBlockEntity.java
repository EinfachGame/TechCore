package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.phone.PhoneManager;
import de.einfachgame.techcore.registry.ModPhones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Speichert den Namen des Telefons und meldet es bei der Telefonzentrale an und ab. */
public class PhoneBlockEntity extends BlockEntity {

    private String name = "";

    public PhoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModPhones.PHONE_ENTITY, pos, state);
    }

    public String getPhoneName() {
        return name;
    }

    public void setPhoneName(String newName) {
        this.name = newName;
        setChanged();
    }

    @Override
    public void setLevel(Level world) {
        super.setLevel(world);
        if (!world.isClientSide() && !name.isEmpty()) {
            PhoneManager.register(GlobalPos.of(world.dimension(), worldPosition), name);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            PhoneManager.unregister(GlobalPos.of(level.dimension(), worldPosition));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putString("Name", name);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        name = view.getStringOr("Name", "");
        if (level != null && !level.isClientSide() && !name.isEmpty()) {
            PhoneManager.register(GlobalPos.of(level.dimension(), worldPosition), name);
        }
    }
}
