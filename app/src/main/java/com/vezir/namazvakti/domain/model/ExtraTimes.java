package com.vezir.namazvakti.domain.model;

/**
 * Opsiyonel ek vakitler, gunduz/gece sureleri ve Hicri tarih bilgisi.
 */
public class ExtraTimes {
    private final int israk;
    private final int duha;
    private final int zeval;
    private final int isfirar;
    private final int geceYarisi;
    private final int teheccud;
    private final int gunduzSuresiDk;
    private final int geceSuresiDk;
    private final String hicriTarih;

    public ExtraTimes(int israk, int duha, int zeval, int isfirar,
                      int geceYarisi, int teheccud,
                      int gunduzSuresiDk, int geceSuresiDk,
                      String hicriTarih) {
        this.israk = israk;
        this.duha = duha;
        this.zeval = zeval;
        this.isfirar = isfirar;
        this.geceYarisi = geceYarisi;
        this.teheccud = teheccud;
        this.gunduzSuresiDk = gunduzSuresiDk;
        this.geceSuresiDk = geceSuresiDk;
        this.hicriTarih = hicriTarih;
    }

    public int getIsrak() { return israk; }
    public int getDuha() { return duha; }
    public int getZeval() { return zeval; }
    public int getIsfirar() { return isfirar; }
    public int getGeceYarisi() { return geceYarisi; }
    public int getTeheccud() { return teheccud; }
    public int getGunduzSuresiDk() { return gunduzSuresiDk; }
    public int getGeceSuresiDk() { return geceSuresiDk; }
    public String getHicriTarih() { return hicriTarih; }
}
