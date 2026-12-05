package justfatlard.kragle.mixin;

import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The lectern behind the book a lectern's menu reads: the menu holds only the book. */
@Mixin(targets = "net.minecraft.world.level.block.entity.LecternBlockEntity$1")
public interface LecternBookAccess {
	@Accessor("this$0")
	LecternBlockEntity kragle$lectern();
}
