package plugin.siren.Utils.Data;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

/**
 * The persisted container for every player the server has seen - written to
 * {@code Data/PlayerIndex.json} through the same Config machinery the mod's
 * settings use.
 *
 * <p>This file is DATA, not settings. Server owners should not hand-edit it
 * while the server runs, since {@link plugin.siren.Utils.PlayerIndex} holds
 * the live authoritative copy and rewrites this file from it.</p>
 */
public class PlayerIndexData {

    public static final BuilderCodec<PlayerIndexData> CODEC = BuilderCodec.builder(PlayerIndexData.class, PlayerIndexData::new)
            .append(new KeyedCodec<PlayerRecord[]>("Players", ArrayCodec.ofBuilderCodec(PlayerRecord.CODEC, PlayerRecord[]::new)),
                    (data, value) -> data.Players = value == null ? new PlayerRecord[0] : value,
                    (data) -> data.Players)
            .add()
            .build();

    private PlayerRecord[] Players = new PlayerRecord[0];

    public PlayerIndexData(){
    }

    public PlayerRecord[] getPlayers(){
        return Players;
    }

    public void setPlayers(PlayerRecord[] players){
        this.Players = players;
    }
}
