package filosofos;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;

public class Main {
    
    static class Licencia {
        private final ReentrantLock lock = new ReentrantLock();
        private final String nombre;
        
        Licencia(String nombre) {
            this.nombre = nombre;
        }
    }
    
    static class Desarrollador {
        private final int id;
        private final Licencia primero;
        private final Licencia segundo;
        
        Desarrollador(int id, Licencia l1, Licencia l2) {
            this.id = id;
            // Orden global: siempre el menor ID de licencia primero
            if (System.identityHashCode(l1) < System.identityHashCode(l2)) {
                this.primero = l1;
                this.segundo = l2;
            } else {
                this.primero = l2;
                this.segundo = l1;
            }
        }
        
        void programar() throws InterruptedException {
            primero.lock.lock();
            try {
                System.out.println("Dev-" + id + " adquirió " + primero.nombre);
                Thread.sleep(50);
                
                segundo.lock.lock();
                try {
                    System.out.println("Dev-" + id + " adquirió " + segundo.nombre);
                    System.out.println("Dev-" + id + " ► COMPILANDO...");
                    Thread.sleep(100);
                } finally {
                    segundo.lock.unlock();
                    System.out.println("Dev-" + id + " liberó " + segundo.nombre);
                }
            } finally {
                primero.lock.unlock();
                System.out.println("Dev-" + id + " liberó " + primero.nombre);
            }
        }
    }
    public static void main(String[] args) {
        // 1. DECLARATIVO: Crear 5 licencias con IntStream + mapToObj
        Licencia[] licencias = IntStream.rangeClosed(1, 5)
            .mapToObj(i -> new Licencia("Licencia-IDE-" + i))
            .toArray(Licencia[]::new);
        
        // 2. FUNCIONAL: Crear desarrolladores y ejecutarlos con virtual threads
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 5)
                .mapToObj(i -> new Desarrollador(i, licencias[i], licencias[(i + 1) % 5]))
                .map(dev -> CompletableFuture.runAsync(() -> {
                    try {
                        // Cada desarrollador hace una tarea de compilación
                            dev.programar();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }, executor))
                .forEach(CompletableFuture::join); // Esperar completación de todos
        }
        
        System.out.println("\n✓ Todos los desarrolladores terminaron sin deadlock");
    }
}