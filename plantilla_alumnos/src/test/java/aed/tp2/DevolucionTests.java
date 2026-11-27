package aed.tp2;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Un test por cada punto de "Lo que hay que arreglar" del FEEDBACK.md.
// Con el código que entregaron, estos tests fallan. Cuando lo arreglen, tienen que pasar
// (y los de la cátedra tienen que seguir pasando).
public class DevolucionTests {
    private AirMiles am;

    @BeforeEach
    void setUp() {
        am = new AirMiles();
    }

    // Punto 1: rankingMillas deja a los usuarios con un handle que ya no está en el heap

    @Test
    void punto1_rankingDespuesDeUnEmpateYCanjes() {
        // Usuarios 1 y 3 empatan con 100, el 2 tiene 50. Después del ranking, 1 y 3 canjean.
        am.registrarUsuario(1); am.registrarUsuario(2); am.registrarUsuario(3);
        am.acumularMillas(1, 100, "NoPromo");
        am.acumularMillas(2, 50, "NoPromo");
        am.acumularMillas(3, 100, "NoPromo");
        am.rankingMillas(1);
        am.canjearMillas(1, 90);   // 1 queda con 10
        am.canjearMillas(3, 70);   // 3 queda con 30
        // Saldos: 2 tiene 50, 3 tiene 30, 1 tiene 10
        assertArrayEquals(new int[]{2, 3, 1}, am.rankingMillas(3));
    }

    // Punto 2: elMasCanjeador no cuenta las transferencias
    @Test
    void punto2_laTransferenciaCuentaParaElMasCanjeador() {
        am.registrarUsuario(1); am.registrarUsuario(2); am.registrarUsuario(3);
        am.acumularMillas(1, 1000, "NoPromo");
        am.acumularMillas(2, 1000, "NoPromo");
        am.canjearMillas(1, 100);
        am.transferirMillas(2, 3, 200);           // 2 gastó 200 contra 100 de 1
        assertEquals(2, am.elMasCanjeador());
    }

    // Punto 3: la categoría se calcula con las millas disponibles
    @Test
    void punto3_categoriaPorMillasTotales() {
        am.registrarUsuario(1);
        am.acumularMillas(1, 100000, "NoPromo");
        assertEquals("Oro", am.consultarCategoria(1));
        am.canjearMillas(1, 95000);               // canjear no baja la categoría
        assertEquals("Oro", am.consultarCategoria(1));
    }

    @Test
    void punto3_transferenciaRecibidaNoSubeLaCategoria() {
        am.registrarUsuario(1); am.registrarUsuario(2);
        am.acumularMillas(1, 20000, "NoPromo");
        am.transferirMillas(1, 2, 15000);         // 2 tiene 15000 disponibles pero 0 totales
        assertEquals("Bronce", am.consultarCategoria(2));
    }

    // Punto 5: un vuelo que se pasa del tope se lleva la promo entera
    // Valen las dos formas que vimos en la materia: ese vuelo va sin promo (200),
    // o la promo solo para el tramo que entra en el tope y el resto sin promo (300 + 100 = 400).
    @Test
    void punto5_unVueloQueSePasaDelTopeNoSeLlevaLaPromoEntera() {
        am.registrarUsuario(1);
        am.iniciarPromocionConTope("Relampago", 3.0, 300);
        am.acumularMillas(1, 200, "Relampago");   // con la promo entera serían 600
        double gano = am.consultarSaldo(1);
        assertTrue(Math.abs(gano - 200) < 1e-9 || Math.abs(gano - 400) < 1e-9, "ganó " + gano);
    }
}
