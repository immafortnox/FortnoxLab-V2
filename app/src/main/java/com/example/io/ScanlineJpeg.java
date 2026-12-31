package com.example.io;

import java.io.IOException;
import java.io.OutputStream;

/** Baseline JPEG, full chroma resolution and unit quantization. One continuous
 * scan, including DC prediction across input strips. Caller owns the stream. */
public final class ScanlineJpeg {
    private static final int[] ZIG = {
        0,1,8,16,9,2,3,10,17,24,32,25,18,11,4,5,
        12,19,26,33,40,48,41,34,27,20,13,6,7,14,21,28,
        35,42,49,56,57,50,43,36,29,22,15,23,30,37,44,51,
        58,59,52,45,38,31,39,46,53,60,61,54,47,55,62,63
    };
    private static final float[] BASIS = new float[64];
    static {
        for (int k=0; k<8; k++) for (int i=0; i<8; i++)
            BASIS[k*8+i]=(float)(Math.cos(Math.PI*(2*i+1)*k/16)*(k==0 ? Math.sqrt(.125) : .5));
    }
    private final OutputStream out;
    private final int width, height;
    // Avoid a synchronized OutputStream call for every entropy-coded byte.
    private final byte[] entropy = new byte[32768];
    private int pending;
    private int rows, bitCount, buffer;
    private final int[] previous = new int[3], codes = new int[256], lengths = new int[256];
    private final float[] channels = new float[192], temp = new float[64], dct = new float[64];

    public ScanlineJpeg(OutputStream out, int width, int height) throws IOException {
        if (width<1 || height<1 || width>65535 || height>65535) throw new IllegalArgumentException();
        this.out=out;
        this.width=width;
        this.height=height;
        word(0xffd8);
        word(0xffe0); word(16);
        out.write(new byte[]{74,70,73,70,0,1,1,0,0,1,0,1,0,0});
        word(0xffdb); word(67); out.write(0);
        for (int i=0;i<64;i++) out.write(1);
        word(0xffc0); word(17); out.write(8); word(height); word(width); out.write(3);
        for (int c=1;c<=3;c++) { out.write(c); out.write(0x11); out.write(0); }
        // Canonical tables shared by Y, Cb and Cr. Short codes for dense low runs.
        word(0xffc4); word(2+17+12+17+162); out.write(0);
        for (int n=1;n<=16;n++) out.write(n==4 ? 12 : 0);
        for (int n=0;n<12;n++) out.write(n);
        out.write(0x10);
        int[] counts={0,0,0,3,5,3,4,6,0,0,0,141};
        for (int n=1;n<=16;n++) out.write(n<counts.length ? counts[n] : 0);
        int[] symbols=new int[162];
        int j=0;
        for (int i=1;i<=7;i++) symbols[j++]=i;
        symbols[j++]=0;
        for (int i=8;i<=10;i++) symbols[j++]=i;
        for (int r=1;r<16;r++) for (int i=1;i<=10;i++) symbols[j++]=r*16+i;
        symbols[j]=0xf0;
        int code=0;
        j=0;
        for (int n=1;n<counts.length;n++,code<<=1) {
            for (int i=0;i<counts[n];i++) {
                int symbol=symbols[j++];
                codes[symbol]=code++;
                lengths[symbol]=n;
                out.write(symbol);
            }
        }
        word(0xffda); word(12); out.write(3);
        for (int c=1;c<=3;c++) { out.write(c); out.write(0); }
        out.write(0); out.write(63); out.write(0);
    }

    private void word(int n) throws IOException { out.write(n>>>8); out.write(n&255); }

    private void bits(int value,int n) throws IOException {
        buffer=(buffer<<n)|(value&((1<<n)-1));
        bitCount+=n;
        while (bitCount>=8) {
            bitCount-=8;
            int b=(buffer>>>bitCount)&255;
            entropy[pending++] = (byte)b;
            if (b==255) entropy[pending++] = 0;
            if (pending >= entropy.length - 1) {
                out.write(entropy, 0, pending);
                pending = 0;
            }
        }
    }

    private void ac(int symbol) throws IOException { bits(codes[symbol],lengths[symbol]); }

    // Separable orthonormal DCT. Transpose each pass to keep both reads contiguous.
    private static void transform(float[] src,int offset,float[] dst) {
        for (int row=0;row<8;row++,offset+=8) {
            for (int k=0;k<8;k++) {
                int b=k*8;
                float sum=0;
                for(int x=0;x<8;x++) sum+=src[offset+x]*BASIS[b+x];
                dst[b+row]=sum;
            }
        }
    }

    private void block(int c) throws IOException {
        transform(channels,c*64,temp);
        transform(temp,0,dct);
        int dc=Math.round(dct[0]);
        int delta=dc-previous[c];
        previous[c]=dc;
        int n=32-Integer.numberOfLeadingZeros(Math.abs(delta));
        bits(n,4);
        bits(delta<0 ? delta-1 : delta,n);
        int zeros=0;
        for(int i=1;i<64;i++) {
            int v=Math.round(dct[ZIG[i]]);
            if (v==0) { zeros++; continue; }
            while(zeros>=16) { ac(0xf0); zeros-=16; }
            n=32-Integer.numberOfLeadingZeros(Math.abs(v));
            if(n>10) throw new IOException("JPEG AC coefficient overflow");
            ac(zeros*16+n);
            bits(v<0 ? v-1 : v,n);
            zeros=0;
        }
        if(zeros!=0) ac(0);
    }

    public void writeRows(int[] argb,int count) throws IOException {
        if(count<=0 || rows+count>height || (count%8!=0 && rows+count!=height) ||
                (long)width*count>argb.length) throw new IllegalArgumentException();
        for(int y=0;y<count;y+=8) for(int x=0;x<width;x+=8) {
            for(int dy=0;dy<8;dy++) {
                int start=Math.min(y+dy,count-1)*width;
                for(int dx=0;dx<8;dx++) {
                    int pixel=argb[start+Math.min(x+dx,width-1)];
                    int r=(pixel>>16)&255,g=(pixel>>8)&255,b=pixel&255;
                    float l=.299f*r+.587f*g+.114f*b;
                    int i=dy*8+dx;
                    channels[i]=l-128;
                    channels[i+64]=(b-l)*.564334f;
                    channels[i+128]=(r-l)*.713267f;
                }
            }
            for(int c=0;c<3;c++) block(c);
        }
        rows+=count;
    }

    public void finish() throws IOException {
        if(rows!=height) throw new IOException("Incomplete JPEG");
        if(bitCount>0) bits(255,8-bitCount);
        out.write(entropy, 0, pending);
        pending = 0;
        word(0xffd9);
    }
}
