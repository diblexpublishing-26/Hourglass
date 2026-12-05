package com.rukn.hourglass;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.SystemClock;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** OpenGL ES scene: real 3D geometry and projected, time-driven 3D particles.
 * Sand is an efficient visual approximation, not a granular physics solver. */
final class SandGlass3D extends GLSurfaceView {
    SandGlass3D(Context context, MainActivity state) {
        super(context);
        setEGLContextClientVersion(2);
        setRenderer(new Scene(state));
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }
    private static final class Scene implements GLSurfaceView.Renderer {
        final MainActivity state;
        final float[] projection = new float[16], view = new float[16], model = new float[16], mv = new float[16], mvp = new float[16];
        int program, aPos, aNormal, uMvp, uModel, uColor, uGlass;
        float aspect = 1;
        Mesh glass, caps, sandCache;
        int lastSandStep=-1;
        final float[] seeds = new float[120];
        Scene(MainActivity activity) { state=activity; Random r=new Random(119); for(int i=0;i<seeds.length;i++)seeds[i]=r.nextFloat(); }
        static int shader(int type,String source){int id=GLES20.glCreateShader(type); GLES20.glShaderSource(id,source);GLES20.glCompileShader(id);int[] ok=new int[1];GLES20.glGetShaderiv(id,GLES20.GL_COMPILE_STATUS,ok,0);if(ok[0]==0)throw new IllegalStateException(GLES20.glGetShaderInfoLog(id));return id;}
        @Override public void onSurfaceCreated(GL10 ignored,EGLConfig config){
            String vs="uniform mat4 uMVP; uniform mat4 uModel; attribute vec3 aPosition; attribute vec3 aNormal; varying vec3 vNormal; varying vec3 vPosition; void main(){ vec4 p=uModel*vec4(aPosition,1.0); vPosition=p.xyz; vNormal=normalize(mat3(uModel)*aNormal); gl_Position=uMVP*vec4(aPosition,1.0); }";
            String fs="precision mediump float; uniform vec4 uColor; uniform float uGlass; varying vec3 vNormal; varying vec3 vPosition; void main(){vec3 n=normalize(vNormal); float light=max(dot(n,normalize(vec3(-0.5,0.8,1.0))),0.0); float rim=pow(1.0-abs(n.z),2.2); vec3 col=uColor.rgb*(0.48+0.52*light)+vec3(0.32,0.29,0.22)*pow(max(dot(reflect(-normalize(vec3(-0.5,0.8,1.0)),n),vec3(0.,0.,1.)),0.0),22.0); float alpha=uColor.a; if(uGlass>0.5){col=vec3(0.52,0.72,0.73)+light*0.13; alpha=uColor.a*(0.30+rim*1.4);} gl_FragColor=vec4(col,alpha);}";
            program=GLES20.glCreateProgram();GLES20.glAttachShader(program,shader(GLES20.GL_VERTEX_SHADER,vs));GLES20.glAttachShader(program,shader(GLES20.GL_FRAGMENT_SHADER,fs));GLES20.glLinkProgram(program);int[] linked=new int[1];GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,linked,0);if(linked[0]==0)throw new IllegalStateException(GLES20.glGetProgramInfoLog(program));
            aPos=GLES20.glGetAttribLocation(program,"aPosition");aNormal=GLES20.glGetAttribLocation(program,"aNormal");uMvp=GLES20.glGetUniformLocation(program,"uMVP");uModel=GLES20.glGetUniformLocation(program,"uModel");uColor=GLES20.glGetUniformLocation(program,"uColor");uGlass=GLES20.glGetUniformLocation(program,"uGlass");
            glass=makeGlass();caps=makeCaps(); GLES20.glEnable(GLES20.GL_DEPTH_TEST);GLES20.glClearColor(.067f,.078f,.082f,1);
        }
        @Override public void onSurfaceChanged(GL10 gl,int width,int height){GLES20.glViewport(0,0,width,height);aspect=(float)width/Math.max(1,height);Matrix.frustumM(projection,0,-aspect,aspect,-1,1,2.2f,30f);Matrix.setLookAtM(view,0,0,0,7.5f,0,0,0,0,1,0);}
        @Override public void onDrawFrame(GL10 gl){
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);GLES20.glUseProgram(program);
            Matrix.setIdentityM(model,0);long now=SystemClock.elapsedRealtime();long fs=state.flipStart;float turn=state.running&&fs>0?Math.min(1f,Math.max(0f,(now-fs)/720f)):1f;float smooth=turn*turn*(3-2*turn);Matrix.rotateM(model,0,180*(1-smooth),0,0,1);Matrix.rotateM(model,0,-9,0,1,0);Matrix.rotateM(model,0,5,1,0,0);
            Matrix.multiplyMM(mv,0,view,0,model,0);Matrix.multiplyMM(mvp,0,projection,0,mv,0);GLES20.glUniformMatrix4fv(uMvp,1,false,mvp,0);GLES20.glUniformMatrix4fv(uModel,1,false,model,0);
            long duration=state.duration;float remaining=duration>0?Math.max(0,Math.min(1,(float)state.currentRemaining()/duration)):0;
            int step=Math.round(remaining*1200); if(sandCache==null||step!=lastSandStep){sandCache=makeSand(remaining);lastSandStep=step;} draw(sandCache,.77f,.56f,.30f,1,false);
            draw(caps,.70f,.49f,.25f,1,false);
            if(state.running&&turn>=1&&remaining>0)draw(makeParticles(now,remaining),.95f,.75f,.45f,1,false);
            GLES20.glEnable(GLES20.GL_BLEND);GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,GLES20.GL_ONE_MINUS_SRC_ALPHA);GLES20.glDepthMask(false);draw(glass,.58f,.75f,.76f,.26f,true);GLES20.glDepthMask(true);GLES20.glDisable(GLES20.GL_BLEND);
        }
        void draw(Mesh m,float r,float g,float b,float alpha,boolean transparent){if(m.count==0)return;GLES20.glUniform4f(uColor,r,g,b,alpha);GLES20.glUniform1f(uGlass,transparent?1:0);m.data.position(0);GLES20.glEnableVertexAttribArray(aPos);GLES20.glVertexAttribPointer(aPos,3,GLES20.GL_FLOAT,false,24,m.data);m.data.position(3);GLES20.glEnableVertexAttribArray(aNormal);GLES20.glVertexAttribPointer(aNormal,3,GLES20.GL_FLOAT,false,24,m.data);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,m.count);GLES20.glDisableVertexAttribArray(aPos);GLES20.glDisableVertexAttribArray(aNormal);}
        static float radius(float y){return .045f+.72f*(float)Math.pow(Math.min(1,Math.abs(y)/1.45f),.72);}
        static Mesh makeGlass(){Builder b=new Builder();int n=48, levels=60;for(int j=0;j<levels;j++){float y0=-1.45f+2.9f*j/levels,y1=-1.45f+2.9f*(j+1)/levels;b.band(y0,radius(y0),y1,radius(y1),n);}return b.mesh();}
        static Mesh makeCaps(){Builder b=new Builder();for(int k=0;k<2;k++){float y=k==0?-1.49f:1.39f;b.band(y,.87f,y+.10f,.87f,48);b.disk(y,.87f,false,48);b.disk(y+.10f,.87f,true,48);}return b.mesh();}
        static Mesh makeSand(float f){Builder b=new Builder();int n=40;
            if(f>.0001f){float top=1.42f*f;int levels=28;for(int j=0;j<levels;j++){float y0=top*j/levels,y1=top*(j+1)/levels;b.band(y0,Math.max(.01f,radius(y0)-.025f),y1,Math.max(.01f,radius(y1)-.025f),n);}float r=Math.max(.01f,radius(top)-.025f);b.coneSurface(top,r,Math.max(.005f,top-Math.min(.12f,top*.3f)),n);}
            float filled=1-f;if(filled>.0001f){float peak=-1.42f+1.40f*filled;int levels=28;for(int j=0;j<levels;j++){float y0=-1.42f+(peak+1.42f)*j/levels,y1=-1.42f+(peak+1.42f)*(j+1)/levels;float rr0=Math.min(radius(y0)-.025f,.72f*(peak-y0)/(peak+1.42f));float rr1=Math.min(radius(y1)-.025f,.72f*(peak-y1)/(peak+1.42f));b.band(y0,Math.max(0,rr0),y1,Math.max(0,rr1),n);}b.disk(-1.42f,.72f,false,n);}
            return b.mesh();}
        Mesh makeParticles(long now,float fraction){Builder b=new Builder();float peak=-1.42f+1.40f*(1-fraction);for(int i=0;i<seeds.length;i++){float phase=(now/1250f+seeds[i])%1f;float y=-.03f+(peak+.03f)*phase*phase;float x=(float)Math.sin(i*7.1)*.018f;float z=(float)Math.cos(i*4.2)*.018f;float size=.008f+(i%3)*.002f;b.octahedron(x,y,z,size);}return b.mesh();}
    }
    private static final class Mesh {final FloatBuffer data;final int count;Mesh(float[] values,int length){data=ByteBuffer.allocateDirect(length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();data.put(values,0,length).position(0);count=length/6;}}
    private static final class Builder {
        float[] v=new float[4096]; int length=0;
        void vertex(float x,float y,float z,float nx,float ny,float nz){if(length+6>v.length)v=java.util.Arrays.copyOf(v,v.length*2);v[length++]=x;v[length++]=y;v[length++]=z;v[length++]=nx;v[length++]=ny;v[length++]=nz;}
        void tri(float[] a,float[] b,float[] c){float ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2],vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];float nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;float length=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);if(length<.000001f)return;nx/=length;ny/=length;nz/=length;vertex(a[0],a[1],a[2],nx,ny,nz);vertex(b[0],b[1],b[2],nx,ny,nz);vertex(c[0],c[1],c[2],nx,ny,nz);}
        float[] pt(float y,float r,double a){return new float[]{r*(float)Math.cos(a),y,r*(float)Math.sin(a)};}
        void band(float y0,float r0,float y1,float r1,int n){for(int i=0;i<n;i++){double a=2*Math.PI*i/n,b=2*Math.PI*(i+1)/n;float[] p=pt(y0,r0,a),q=pt(y0,r0,b),r=pt(y1,r1,a),s=pt(y1,r1,b);tri(p,r,q);tri(q,r,s);}}
        void disk(float y,float radius,boolean up,int n){for(int i=0;i<n;i++){float[] a=pt(y,radius,2*Math.PI*i/n),b=pt(y,radius,2*Math.PI*(i+1)/n),center={0,y,0};if(up)tri(center,b,a);else tri(center,a,b);}}
        void coneSurface(float y,float radius,float centerY,int n){for(int i=0;i<n;i++){float[] a=pt(y,radius,2*Math.PI*i/n),b=pt(y,radius,2*Math.PI*(i+1)/n),center={0,centerY,0};tri(center,b,a);}}
        void octahedron(float x,float y,float z,float s){float[] top={x,y+s,z},bottom={x,y-s,z},a={x+s,y,z},b={x,y,z+s},c={x-s,y,z},d={x,y,z-s};tri(top,b,a);tri(top,c,b);tri(top,d,c);tri(top,a,d);tri(bottom,a,b);tri(bottom,b,c);tri(bottom,c,d);tri(bottom,d,a);}
        Mesh mesh(){return new Mesh(v,length);}
    }
}
