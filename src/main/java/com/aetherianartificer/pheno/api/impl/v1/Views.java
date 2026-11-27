package com.aetherianartificer.pheno.api.impl.v1;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The API's contexts, as thin views over Pheno's own. A view is made per run and holds only the context it reads, so
 * nothing is copied. {@code unwrap} goes back the other way, for an API node Pheno parsed and runs itself.
 */
final class Views {

    private Views() {}

    record Action(com.aetherianartificer.pheno.action.ActionContext ctx)
            implements com.aetherianartificer.pheno.api.v1.ActionContext {
        @Override public LivingEntity entity() { return ctx.entity(); }
        @Override public LivingEntity other() { return ctx.other(); }
        @Override public LivingEntity origin() { return ctx.origin(); }
        @Override public Level level() { return ctx.level(); }
        @Override public BlockPos focusBlock() { return ctx.focusBlock(); }
        @Override public Vec3 at() { return ctx.at(); }
        @Override public Vec3 place() { return ctx.place(); }
        @Override public ItemStack item() { return ctx.item(); }
        @Override public com.aetherianartificer.pheno.api.v1.ActionContext withFocusBlock(BlockPos pos) { return new Action(ctx.withFocusBlock(pos)); }
        @Override public com.aetherianartificer.pheno.api.v1.ActionContext withAt(Vec3 place) { return new Action(ctx.withAt(place)); }
        @Override public com.aetherianartificer.pheno.api.v1.ActionContext withItem(ItemStack stack) { return new Action(ctx.withItem(stack)); }
        @Override public com.aetherianartificer.pheno.api.v1.ActionContext retarget(LivingEntity target, LivingEntity counterpart) {
            return new Action(ctx.retarget(target, counterpart));
        }
        @Override public void fail() { ctx.fail(); }
        @Override public boolean succeeded() { return ctx.succeeded(); }
    }

    record Condition(com.aetherianartificer.pheno.condition.ConditionContext ctx)
            implements com.aetherianartificer.pheno.api.v1.ConditionContext {
        @Override public LivingEntity entity() { return ctx.entity(); }
        @Override public LivingEntity other() { return ctx.other(); }
        @Override public LivingEntity origin() { return ctx.origin(); }
        @Override public Level level() { return ctx.level(); }
        @Override public BlockPos pos() { return ctx.pos(); }
        @Override public ItemStack item() { return ctx.item(); }
        @Override public boolean isSubject() { return ctx.subject() != null; }
        @Override public com.aetherianartificer.pheno.api.v1.ConditionContext at(BlockPos pos) { return new Condition(ctx.at(pos)); }
        @Override public com.aetherianartificer.pheno.api.v1.ConditionContext withItem(ItemStack stack) { return new Condition(ctx.withItem(stack)); }
    }

    record Value(com.aetherianartificer.pheno.selector.SelectorContext ctx)
            implements com.aetherianartificer.pheno.api.v1.ValueContext {
        @Override public LivingEntity self() { return ctx.self(); }
        @Override public LivingEntity other() { return ctx.other(); }
        @Override public LivingEntity origin() { return ctx.origin(); }
        @Override public Level level() { return ctx.level(); }
        @Override public Vec3 pos() { return ctx.pos(); }
        @Override public BlockPos focusBlock() { return ctx.focusBlock(); }
    }

    record Block(com.aetherianartificer.pheno.action.block.BlockActionContext ctx)
            implements com.aetherianartificer.pheno.api.v1.BlockActionContext {
        @Override public ServerLevel level() { return ctx.level(); }
        @Override public BlockPos pos() { return ctx.pos(); }
        @Override public LivingEntity cause() { return ctx.cause(); }
        @Override public ItemStack itemRole(String role) { return ctx.itemRole(role); }
        @Override public void setItemRole(String role, ItemStack stack) { ctx.setItemRole(role, stack); }
        @Override public com.aetherianartificer.pheno.api.v1.BlockActionContext at(BlockPos pos) { return new Block(ctx.at(pos)); }
        @Override public void fail() { ctx.fail(); }
        @Override public boolean succeeded() { return ctx.succeeded(); }
    }

    record Item(com.aetherianartificer.pheno.action.item.ItemActionContext ctx)
            implements com.aetherianartificer.pheno.api.v1.ItemActionContext {
        @Override public ItemStack stack() { return ctx.stack(); }
        @Override public LivingEntity holder() { return ctx.holder(); }
    }

    // A context the caller made itself, rather than one Pheno handed it, is rebuilt from what it reads.

    static com.aetherianartificer.pheno.action.ActionContext unwrap(com.aetherianartificer.pheno.api.v1.ActionContext ctx) {
        if (ctx instanceof Action view) return view.ctx();
        LivingEntity origin = ctx.origin() != null ? ctx.origin() : ctx.entity();
        return new com.aetherianartificer.pheno.action.ActionContext(ctx.entity(), ctx.other(), origin)
                .withFocusBlock(ctx.focusBlock()).withAt(ctx.at()).withItem(ctx.item());
    }

    static com.aetherianartificer.pheno.condition.ConditionContext unwrap(com.aetherianartificer.pheno.api.v1.ConditionContext ctx) {
        if (ctx instanceof Condition view) return view.ctx();
        if (ctx.entity() == null) return null;
        var out = new com.aetherianartificer.pheno.condition.ConditionContext(ctx.entity(), ctx.other(), ctx.origin());
        if (ctx.pos() != null && !ctx.pos().equals(ctx.entity().blockPosition())) out = out.at(ctx.pos());
        return ctx.item().isEmpty() ? out : out.withItem(ctx.item());
    }

    static com.aetherianartificer.pheno.selector.SelectorContext unwrap(com.aetherianartificer.pheno.api.v1.ValueContext ctx) {
        if (ctx instanceof Value view) return view.ctx();
        if (ctx.level() == null) return null;
        return new com.aetherianartificer.pheno.selector.SelectorContext(ctx.self(), ctx.other(), ctx.origin(), ctx.level(), ctx.pos());
    }

    static com.aetherianartificer.pheno.action.block.BlockActionContext unwrap(com.aetherianartificer.pheno.api.v1.BlockActionContext ctx) {
        if (ctx instanceof Block view) return view.ctx();
        return new com.aetherianartificer.pheno.action.block.BlockActionContext(ctx.level(), ctx.pos(), ctx.cause());
    }

    static com.aetherianartificer.pheno.action.item.ItemActionContext unwrap(com.aetherianartificer.pheno.api.v1.ItemActionContext ctx) {
        if (ctx instanceof Item view) return view.ctx();
        return new com.aetherianartificer.pheno.action.item.ItemActionContext(ctx.stack(), ctx.holder());
    }
}
