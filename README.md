# UAS_PBO_SistemManufacture

**Mata Kuliah:** Pemrograman Berorientasi Obyek 2  
**Dosen Pengampu:** Muhammad Ikhwan Fathulloh  

## Kelompok 5
- **Nama:** Aditia Nurwansyah | **NIM:** 23552011329
- **Nama:** Luthfi Fathillah | **NIM:** 23552011209  
- **Nama:** Rajza Muhammad Yasyfa Fajri Sidiq | **NIM:** 23552011039

---

## Deskripsi Proyek

Sistem Manufacturing Management adalah aplikasi berbasis JavaFX yang menerapkan konsep-konsep Object-Oriented Programming (OOP) untuk mengelola proses produksi manufaktur. Sistem ini mencakup manajemen produk, inventori, pesanan produksi, dan operasi manufacturing secara terintegrasi.

---

## Implementasi Konsep OOP

### 1. **Encapsulation (Enkapsulasi)**

Encapsulation diterapkan dengan menyembunyikan detail implementasi internal dan menyediakan akses melalui getter/setter methods.

**Contoh implementasi:**

```java
// Dalam class Product.java
public abstract class Product {
    protected StringProperty productId;     // Protected untuk inheritance
    protected StringProperty productName;
    protected IntegerProperty quantity;
    protected DoubleProperty unitCost;
    
    // Getter methods untuk akses data
    public String getProductId() { return productId.get(); }
    public String getProductName() { return productName.get(); }
    
    // Setter methods untuk modifikasi data
    public void setProductId(String productId) { this.productId.set(productId); }
    public void setProductName(String productName) { this.productName.set(productName); }
}
```

**Keunggulan:**
- Data internal dilindungi dari akses langsung
- Kontrol akses melalui methods yang telah didefinisikan
- Validasi data dapat dilakukan di setter methods

### 2. **Inheritance (Pewarisan)**

Inheritance digunakan untuk membuat hierarki class yang memungkinkan reuse code dan spesialisasi.

**Implementasi:**

```java
// Abstract base class
public abstract class Product {
    // Common properties dan methods
    protected StringProperty productId;
    protected StringProperty category;
    
    // Abstract methods yang harus diimplementasi subclass
    public abstract void calculateProductionCost();
    public abstract void updateQualityStatus();
    public abstract String getProductionRequirements();
}

// Concrete subclass - AutomotiveProduct
public class AutomotiveProduct extends Product {
    private String vehicleType;
    private String engineSpec;
    private String safetyRating;
    
    @Override
    public void calculateProductionCost() {
        // Implementasi khusus untuk produk automotive
        double baseCost = getUnitCost();
        double materialCost = baseCost * 0.6;
        double laborCost = baseCost * 0.25;
        double overheadCost = baseCost * 0.15;
        double qualityTestingCost = baseCost * 0.05;
        // ... implementasi lengkap
    }
}

// Concrete subclass - ElectronicsProduct  
public class ElectronicsProduct extends Product {
    private String circuitType;
    private String powerRating;
    
    @Override
    public void calculateProductionCost() {
        // Implementasi khusus untuk produk elektronik
        double baseCost = getUnitCost();
        double componentCost = baseCost * 0.5;
        double assemblyLaborCost = baseCost * 0.2;
        // ... implementasi berbeda dari automotive
    }
}
```

**Keunggulan:**
- Code reusability melalui base class Product
- Spesialisasi melalui subclass untuk berbagai kategori produk
- Konsistensi interface melalui abstract methods

### 3. **Polymorphism (Polimorfisme)**

Polymorphism memungkinkan objek dari class yang berbeda diperlakukan dengan cara yang sama melalui interface yang sama.

**Implementasi:**

```java
// Dalam ProductFactory.java - Factory Pattern
public class ProductFactory {
    public static Product createProduct(String category, String productId, 
                                      String productName, int quantity, double unitCost) {
        switch (category.toUpperCase()) {
            case "AUTOMOTIVE":
                return new AutomotiveProduct(productId, productName, quantity, unitCost);
            case "ELECTRONICS":
                return new ElectronicsProduct(productId, productName, quantity, unitCost);
            case "FURNITURE":
                return new FurnitureProduct(productId, productName, quantity, unitCost);
            default:
                throw new IllegalArgumentException("Unknown product category: " + category);
        }
    }
}

// Penggunaan polymorphism
List<Product> products = new ArrayList<>();
products.add(ProductFactory.createProduct("AUTOMOTIVE", "A001", "Car Engine", 10, 5000));
products.add(ProductFactory.createProduct("ELECTRONICS", "E001", "Smartphone", 50, 800));

// Polymorphic behavior - method yang sama menghasilkan behavior berbeda
for (Product product : products) {
    product.calculateProductionCost();    // Behavior berbeda per subclass
    product.updateQualityStatus();        // Behavior berbeda per subclass
    System.out.println(product.getProductionRequirements()); // Output berbeda
}
```

**Keunggulan:**
- Fleksibilitas dalam menangani berbagai tipe produk
- Code yang lebih maintainable dan extensible
- Runtime binding untuk method resolution

### 4. **Abstraction (Abstraksi)**

Abstraction menyembunyikan kompleksitas implementasi dan hanya menampilkan interface yang relevan.

**Implementasi:**

```java
// Abstract class Product menyediakan template
public abstract class Product {
    // Concrete methods yang dapat digunakan semua subclass
    public double getTotalCost() {
        return quantity.get() * unitCost.get();
    }
    
    public String getPriorityLabel() {
        switch (priority.get()) {
            case 1: return "URGENT";
            case 2: return "HIGH";
            case 3: return "MEDIUM";
            case 4: return "LOW";
            case 5: return "DEFERRED";
            default: return "MEDIUM";
        }
    }
    
    // Abstract methods - harus diimplementasi subclass
    public abstract void calculateProductionCost();
    public abstract void updateQualityStatus();
    public abstract String getProductionRequirements();
}
```

---

UAS Pemrograman Berorientasi Obyek 2*
