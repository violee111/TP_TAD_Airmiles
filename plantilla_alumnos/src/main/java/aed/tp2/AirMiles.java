package aed.tp2;

import java.util.ArrayList;

// la complejidad comentada en los comentarios (valga la reduncncia) son el caso promedio, 
// el peor caso son los del enunciadoo y estan en el archivo de justificacionda en los comentarios (valga la reduncncia) son el caso promedio, 
// el peor caso son los del enunciadoo y estan en el archivo de justificacion
public class AirMiles implements SistemaAirMiles {
    private ABB<Integer, Usuario> usuarios;
    private Trie<Promocion> promociones;
    private Heap<Usuario> rankingHeap;

    private Usuario masAcumulador;
    private Usuario masCanjeador;
    
    // constructor de AirMiles, que inicializa las estructuras vacías en O(1)
    public AirMiles() {
        this.usuarios = new ABB<>();
        this.promociones = new Trie<>();
        this.rankingHeap = new Heap<>();
        this.masAcumulador = null;
        this.masCanjeador = null;
    }

    //da de alta un usuario nuevo en O(log (U))
    @Override
    public void registrarUsuario(int id) {
        Usuario nuevo = new Usuario(id); // instancia usuario en O(1)
        this.usuarios.agregar_nuevo_usuario(id, nuevo); // lo inserta en el ABB en O(log (U))

        Handle<Usuario> handle = this.rankingHeap.agregar(nuevo); //en cola en el heap en O(log (U))
        nuevo.setHandleHeap(handle); // asocia el handle al usuario en O(1)

        actualizarExtremos(nuevo); // actualiza puneros extremos en O(1)
    }

    //funcion auxiliar para actualizar extremos
    private void actualizarExtremos (Usuario u) {
        if (this.masAcumulador == null) {
            this.masAcumulador = u;
        } else if (u.getMontoMillasHist() > this.masAcumulador.getMontoMillasHist() || u.getMontoMillasHist() == this.masAcumulador.getMontoMillasHist() && u.getId() < this.masAcumulador.getId()) {
            this.masAcumulador = u;
        }
        if (this.masCanjeador == null) {
            this.masCanjeador = u;
        } else if (u.getMillasCanjeadasHist() > this.masCanjeador.getMillasCanjeadasHist() || u.getMillasCanjeadasHist() == this.masCanjeador.getMillasCanjeadasHist() && u.getId() < this.masCanjeador.getId()) {
            this.masCanjeador = u;
        }
    }

    //da de alta un usuario nuevo con bono de referido en O(log (U))
    // misma forma que registrarUsuario pero con bonoReferido y acreditando millas al referidor
    public void registrarUsuarioConReferidor(int id, int ref) {
        Usuario nuevo = new Usuario(id); //registra usuario con bonoReferido
        this.usuarios.agregar_nuevo_usuario(id, nuevo);

        Handle<Usuario> handleDeNuevo = this.rankingHeap.agregar(nuevo); //lo agrega a ABB y lo inserta en el heap, que lo ubixa donde correspone en el handle por las 500 millas
        nuevo.setHandleHeap(handleDeNuevo);

        //le sumamos 500 millas al nuevo usuario
        nuevo.acreditarMillas(500.0);
        nuevo.getHandleHeap().modificar(nuevo);  
        actualizarExtremos(nuevo);

        Usuario referidor = this.usuarios.obtener(ref); // busca el referidor en el ABB
        if (referidor != null) {
            referidor.acreditarMillas(500.0);
            if (referidor.getHandleHeap() != null) {
                referidor.getHandleHeap().modificar(referidor); //cambia saldo del referidor, entonces cambia prioridad en el heap
                actualizarExtremos(referidor);
            }
        }
        actualizarExtremos(nuevo);
    } // en total cuasta O(log U) + O(1) = O(log U) 

    // acrediat millas por vuelvo teniendo en cuenta las promociones activas y su factor en O(log (U) + |L|)
    public void acumularMillas(int id, double distancia, String nombrePromo) {
        Usuario valor = this.usuarios.obtener(id);  
        double factorCate = valor.factorCategoria(); 
        double millas_a_sumar = distancia * factorCate;
        Promocion promo = null;

        if (nombrePromo != null) {
            promo = this.promociones.obtener(nombrePromo); // busca en el Trie en O(|L|)
            if (promo != null) {
                double candidato = distancia * factorCate * promo.getFactor();

                if (promo.tieneTope()) {
                    double restanteTope = promo.getTope() - promo.getMillasTotales();

                    // vemos si el vuelo entra en lo que queda restante de la promocion con tope.
                    if (candidato <= restanteTope) {
                        millas_a_sumar = candidato;
                        promo.sumaMillasTotales(candidato);
                    } else {//decidimos que si el vuelo supera al restante tope  se le aplicara la promocion hasta compeltar el tope de la promocion y luego
                            // la distancia que este usuario viaje apartie de haber completado el tope de la promocion se acumularan como distancia restante* factorcategoria 
                        double distanciaParaLlegarAlTope = restanteTope/(factorCate * promo.getFactor());
                        double distanciaQueYaNoCuentaConFactorPromo = distancia - distanciaParaLlegarAlTope;

                        millas_a_sumar = restanteTope + distanciaQueYaNoCuentaConFactorPromo * factorCate;

                        promo.sumaMillasTotales(restanteTope);
                    }

                    if (promo.alcanzaTope()) {
                        this.promociones.eliminar(nombrePromo); //se elimina la promo del Trie en O(|L|)
                    }

                } else {
                    millas_a_sumar = candidato;
                    promo.sumaMillasTotales(candidato);
                }
            }
        }   

        valor.acreditarMillas(millas_a_sumar);
        valor.getHandleHeap().modificar(valor); 
        actualizarExtremos(valor); 

    }

    // canjea millas del usuario en O(log(U))
    public void canjearMillas(int id, double cantidad) {
        Usuario u = this.usuarios.obtener(id);
        if (u == null) {
            return;
        }
        //no me di cuenta que puse el mismo nombre, pero este canjearMillas es el implementado en Usuario
        u.canjearMillas(cantidad);
        if (u.getHandleHeap() != null) {
            u.getHandleHeap().modificar(u);
        }
        actualizarExtremos(u);
    }

    // transfiere millas de un usuario a otro en O(log (U))
    public void transferirMillas(int origen, int destino, double cantidad) {
        //busca usuarios rn ABB
        Usuario dador = this.usuarios.obtener(origen);
        Usuario receptor = this.usuarios.obtener(destino);

        // descuenta del usuario "origen" y  acredita en usuario "destino" en O(1)
        if ((dador != null && receptor != null && dador != receptor) && cantidad <= dador.getMillasDisponibles() && cantidad >0) {
            dador.debitarTransferencia(cantidad); // ahora sí incrementa millasCanjeadasHist
            receptor.acreditarTransferencia(cantidad);
            dador.registrarInteraccionCon(receptor);
            receptor.registrarInteraccionCon(dador);
            
        // modifica prioridad de usuarios en heap en O(log (U))
            dador.getHandleHeap().modificar(dador);
            receptor.getHandleHeap().modificar(receptor);

            actualizarExtremos(dador);
        }
    }

    // consulta saldo disponible de millas de un usuario en O(log (U))
    public double consultarSaldo(int id) {
        Usuario u = this.usuarios.obtener(id);
        if (u == null) {
            return 0.0;
        }
        return u.getMillasDisponibles();
    }

    // consulta categoría de un usuario en O(log (U))
    public String consultarCategoria(int id) {
       Usuario u = this.usuarios.obtener(id);
       return u.uConsultarCategoria();
    }

    // devuelve los n usuarios con mayor cantidad de millas disponibles en O(n log (U))
    public int[] rankingMillas(int n) {
        int totalEnElHeap = this.rankingHeap.tamaño();
        int k = n; // inicializo k con n, que es la cantidad de usuarios que quiero devolver
        if (n > totalEnElHeap) {
            k = totalEnElHeap; // si n es mayor que la cantidad de usuarios, devuelv todos los usuarios
        }

        int[] res = new int[k];
        Usuario[] usuariosDesencolados = new Usuario[k]; // para guardar temporalmente los desencolados y depsues poder restaurar

        for (int i = 0; i < k; i += 1) {
            Usuario max = this.rankingHeap.desencolar(); // desencola el maximo del heap en O(log (U))
            res[i] = max.getId(); // guarda el id del maximo en res
            usuariosDesencolados[i] = max; // guarda el maximo en el arreglo temporal
        }
        //restauramos el heap original
        for (int i = 0; i < k; i += 1) {
            Usuario u = usuariosDesencolados[i];// correccion agregue  u.setHandleHeap(handle); lo que estaba pasando es que al usar agregar se estaba creando un nuevo handle
                                                // el handleDeheap de ese usuario. Pero en usuario si se veia su atributo handleheap ese nunca se actualizaba lo que generaba un solapamiento cuando se le actualizaba un valor a ese u usuario porque se buscaba a cual direccion de memoeria apuntaba su handleheap y era a esa direcion a la que se la modificaba 
                                                // como esa direccion no era la verdadera direccion por no haberse actualizado creo un solapamiento actualizando un usuario que no debia de ser actualizado porque el handleheap de usuaruio apuntaba a otro handledeheap 
           Handle<Usuario> handle =  this.rankingHeap.agregar(u);
            u.setHandleHeap(handle);
        }
        return res;
    }

    // da de alta una promoción SIN tope en el Trie en O(|L|)
    public void iniciarPromocion(String nombre, double factor) {
        Promocion p = new Promocion(nombre, factor);
        this.promociones.insertar(nombre, p);
    }

    // da de alta una promocion CON tope en el Trie en O(|L|)
    public void iniciarPromocionConTope(String nombre, double factor, double tope) {
        Promocion p = new Promocion(nombre, factor, tope);
        this.promociones.insertar(nombre, p);
    }

    // da de baja una promocion activa en el Trie en O(|L|)
    public void finalizarPromocion(String nombre) {
        this.promociones.eliminar(nombre);
    }

    // devuelve el id del usuario con mas millas acumuladas en O(1)
    public int elMasAcumulador() {
        if (this.masAcumulador == null) {
            return -1;
        }
    return this.masAcumulador.getId();
    }

    // devuelve el id del usuario con mas millas canjeadas en O(1)
    public int elMasCanjeador() {
        if (this.masCanjeador == null) {
            return -1;
        }
        return this.masCanjeador.getId();
    }

    // devuelve un arreglo de tuplas con los pares de usuarios exclusivos, es decir, 
    // que se transfieren millas entre sí en O(U)
    public int[][] paresTransferidoresExclusivos() {
           Iterador <Usuario> iterar = this.usuarios.iterar_arbol();
         

          ArrayList <int[]> lista_de_pares = new ArrayList<int[]>();
          
          while (iterar.haySiguiente()) {

              Usuario u = iterar.siguiente();
                if(!u.esTransferidorInvalido() && u.getContraparteTransferencia()!=null && !(u.getContraparteTransferencia().esTransferidorInvalido()) && u.getContraparteTransferencia().getContraparteTransferencia() == u){ // con esto verifico todo lo necesesario para saber que mis usuarios son ambos transferidoores validos y existen 
                   
                  if (u.getId()< u.getContraparteTransferencia().getId()) { // filtro las tuplas de esta forma me aseguro de que no halla repetidos (a,b)y (b,a).
                      
                   int[] tupla = new int[]{(u.getId()),(u.getContraparteTransferencia().getId())};
                   lista_de_pares.add(tupla);
                  }
                }
          }
          
          int[][] resultado = new int[lista_de_pares.size()][2]; // tengo que pasar todo a una lsita simple porque sino tengo incompatibilidad de tipos 
          for (int i = 0 ; i <lista_de_pares.size(); i++) {
             resultado[i] = lista_de_pares.get(i); 
          } 

          
         return (resultado);
        }
}
