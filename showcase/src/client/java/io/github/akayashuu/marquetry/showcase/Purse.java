package io.github.akayashuu.marquetry.showcase;

import io.github.akayashuu.marquetry.script.HostFunction;
import io.github.akayashuu.marquetry.script.Json;
import java.util.List;
import java.util.Map;

final class Purse {
    private int coins;

    Purse(int coins) {
        this.coins = coins;
    }

    Map<String, HostFunction> functions() {
        return Map.of("coins", given -> Json.of(coins), "pay", this::pay);
    }

    private Json pay(List<Json> given) {
        int price = given.isEmpty() ? 0 : (int) given.getFirst().number();
        if (price <= 0 || price > coins) {
            return Json.Literal.FALSE;
        }
        coins -= price;
        return Json.Literal.TRUE;
    }
}
