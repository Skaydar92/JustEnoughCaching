#!/bin/bash
# Exercise the compiled preview cache with stand-in block types, without booting Minecraft.
set -eu
cd "$(dirname "$0")/.."
jar=$(realpath build/libs/*0.25.0-alpha.1.jar)
work=$(mktemp -d build/pattern.XXXXXX)
cd "$work"
echo 'package net.minecraft.core; public class BlockPos {}' >BlockPos.java
echo 'package net.minecraft.world.level; public interface BlockGetter {}' >BlockGetter.java
echo 'package net.minecraft.world.level.block.state; public class BlockState {}' >BlockState.java
cat >ItemStack.java <<'JAVA'
package net.minecraft.world.item;
public class ItemStack {
    public boolean tagged,empty;
    public int count=1;
    public boolean m_41782_(){return tagged;}
    public boolean m_41619_(){return empty;}
    public int m_41613_(){return count;}
}
JAVA
cat >Block.java <<'JAVA'
package net.minecraft.world.level.block;
import net.minecraft.world.item.ItemStack;
public class Block {
    public int calls;
    public boolean tagged,empty;
    public int count=1;
    public ItemStack m_7397_(net.minecraft.world.level.BlockGetter level,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
        calls++;
        var result=new ItemStack();
        result.tagged=tagged;result.empty=empty;result.count=count;
        return result;
    }
}
JAVA
cat >Check.java <<'JAVA'
import dev.justenoughcaching.PatternDrops;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
public class Check {
    public static void main(String[] args){
        var block=new Block();
        var state=new BlockState();
        var cache=PatternDrops.open();
        for(int i=0;i<10000;i++)cache.pick(block,null,null,state);
        assert block.calls==1;
        cache.pick(block,null,null,new BlockState());
        PatternDrops.open().pick(block,null,null,state);
        assert block.calls==3;
        for(int mode=0;mode<4;mode++){
            Block custom=mode==0?new Block(){
                @Override public ItemStack m_7397_(net.minecraft.world.level.BlockGetter level,net.minecraft.core.BlockPos pos,BlockState s){
                    return super.m_7397_(level,pos,s);
                }
            }:new Block();
            custom.tagged=mode==1;custom.empty=mode==2;custom.count=mode==3?2:1;
            var fresh=PatternDrops.open();
            for(int i=0;i<10;i++)fresh.pick(custom,null,null,state);
            assert custom.calls==10;
        }
        System.setProperty("jeioptimizer.noPatternDrops","true");
        assert PatternDrops.open()==null;
        System.clearProperty("jeioptimizer.noPatternDrops");
        System.setProperty("jec.benchmark","baseline");
        assert PatternDrops.open()==null;
        System.out.println("PASS reuse, isolation, custom pick, tagged, empty, count, opt-out and baseline");
    }
}
JAVA
java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -cp "$jar" -d . *.java
java -ea -cp ".:$jar" Check
