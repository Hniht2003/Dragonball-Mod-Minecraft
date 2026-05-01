package hniht203.dragonball.dragonballmod.entity;

public interface IDragonBallCharacter {
    // Trả về bậc sức mạnh hiện tại (Ví dụ Base = 1, SSJ1 = 2...)
    int getTierLevel();

    // Trả về bậc sức mạnh tối đa của nhân vật
    int getMaxTierLevel();
}