/*
 * Decompiled with CFR 0.152.
 */
package dev.netherrackfurnace;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.phys.Vec3;

public class NetherrackFurnaceMenu
extends FurnaceMenu {
    private final Container container;

    public NetherrackFurnaceMenu(int n, Inventory inventory, Container container, ContainerData containerData) {
        super(n, inventory, container, containerData);
        this.container = container;
    }

    public void clicked(int n, int n2, ContainerInput containerInput, Player player) {
        int n3 = this.container.getItem(2).getCount();
        super.clicked(n, n2, containerInput, player);
        int n4 = n3 - this.container.getItem(2).getCount();
        if (n4 >= 2 && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            ExperienceOrb.award((ServerLevel)serverPlayer.level(), (Vec3)serverPlayer.position(), (int)Math.min(6, n4 / 2));
        }
    }
}

