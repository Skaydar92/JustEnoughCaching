package dev.jeioptimizer.mixin;

import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.gui.drawable.IDrawable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ButtonTest extends WcwtButtonMixin implements IButtonState {
    boolean visible,active;
    public void setActive(boolean value){active=value;}
    public void setVisible(boolean value){visible=value;}
    public void setForcePressed(boolean value){}
    public void setIcon(IDrawable icon){}
    void call(String suffix,Object... args)throws Exception{
        for(var method:WcwtButtonMixin.class.getDeclaredMethods()){
            if(method.getName().equals("optimizer$"+suffix)){
                method.setAccessible(true);
                method.invoke(this,args);
                return;
            }
        }
        throw new AssertionError(suffix);
    }
    boolean skipped()throws Exception{
        var callback=new CallbackInfoReturnable<Object>("createPreview",true);
        call("defer",callback);
        return callback.isCancelled();
    }
    public static void main(String[] args)throws Exception{
        var b=new ButtonTest();
        b.call("begin",b,null);
        b.call("finish",b,null);
        assert !b.visible;
        b.call("begin",b,null);
        assert b.skipped();
        b.call("finish",b,null);
        assert b.visible && !b.active;
        assert !b.skipped();
        System.setProperty("jeioptimizer.noWcwtButton","true");
        b.visible=false;
        b.call("begin",b,null);
        assert b.skipped();
        b.call("finish",b,null);
        assert !b.visible && b.skipped();
        System.setProperty("jeioptimizer.noWcwt","true");
        b.call("begin",b,null);
        assert !b.skipped();
        System.out.println("PASS ineligible, deferred, tick, hide and bypass states");
    }
}
