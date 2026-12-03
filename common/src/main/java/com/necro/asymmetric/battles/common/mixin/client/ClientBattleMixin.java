package com.necro.asymmetric.battles.common.mixin.client;

import com.cobblemon.mod.common.client.battle.ClientBattle;
import com.cobblemon.mod.common.client.battle.ClientBattleActor;
import com.cobblemon.mod.common.client.battle.ClientBattleSide;
import com.cobblemon.mod.common.client.battle.ActiveClientBattlePokemon;
import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.net.messages.server.battle.BattleSelectActionsPacket;
import java.util.List;
import java.util.Arrays;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientBattle.class, remap = false)
public abstract class ClientBattleMixin {   
    @Shadow
    public abstract ClientBattleSide[] getSides();

    @Inject(method = "isPvW", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void overrideIsPvW(CallbackInfoReturnable<Boolean> cir) {

        //very lazy edit of the decompiled bytecode. could probably be better but it was quick and it works
        
        //this works fine as is because it simply checks if the first side contains a player at all
        ClientBattleSide[] sides = getSides();
        ClientBattleSide playerSide = Arrays.stream(sides)
            .filter(side -> side.getActors().stream().anyMatch(actor -> actor.getType() == ActorType.PLAYER))
            .findFirst()
            .orElse(null);

        if (playerSide == null) {
            cir.setReturnValue(false);
            return;
        }
        
        //added additional check to ensure that IsPvW does not return false here because of a dummy on the playerSide
        if (playerSide.getActors().stream().anyMatch(actor -> actor.getType() != ActorType.PLAYER && actor.getActivePokemon().stream().findFirst().map(activePokemon -> activePokemon.getBattlePokemon() != null).orElse(false))) {
            cir.setReturnValue(false);
            return;
        }

        ClientBattleSide otherSide = Arrays.stream(sides)
            .filter(side -> !side.equals(playerSide))
            .findFirst()
            .orElseThrow();

        //this could probably also be rewritten to ignore dummy actors but it doesn't really matter since all dummy actors are WILD anyways
        cir.setReturnValue(otherSide.getActors().stream().allMatch(actor -> actor.getType() == ActorType.WILD));
        return;
    }

    @Inject(method = "findWildActor", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void overridefindWildActor(CallbackInfoReturnable<ClientBattleActor> cir) {

        ClientBattleSide[] sides = this.getSides();
        for (ClientBattleSide side : sides) {
            for (ClientBattleActor actor : side.getActors()) {

                //get the current actor's pokemon data
                ActiveClientBattlePokemon activePokemon = actor.getActivePokemon().stream().findFirst().orElse(null);

                //make sure it does not return an actor here if it is a dummy
                if (actor.getType() == ActorType.WILD && activePokemon.getBattlePokemon() != null) {
                    cir.setReturnValue(actor);
                    return;
                }
            }
        }
        cir.setReturnValue(null);
        return;
    }
}



