package com.helios.sdo;
import android.content.Context;
import android.opengl.GLES20;
import androidx.media3.common.VideoFrameProcessingException;
import androidx.media3.common.util.GlProgram;
import androidx.media3.common.util.GlUtil;
import androidx.media3.common.util.Size;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.BaseGlShaderProgram;
import androidx.media3.effect.GlEffect;
import androidx.media3.effect.GlShaderProgram;
@UnstableApi
final class SolarSharpen implements GlEffect {
 private final float strength;
 SolarSharpen(float strength){this.strength=strength;}
 @Override public GlShaderProgram toGlShaderProgram(Context context, boolean useHdr) throws VideoFrameProcessingException {return new Shader(useHdr,strength);}
 private static final class Shader extends BaseGlShaderProgram {
  private final GlProgram program;
  private final float strength;
  private int width,height;
  private static final String VERT="attribute vec4 aPosition; varying vec2 uv; void main(){gl_Position=aPosition; uv=aPosition.xy*0.5+0.5;}";
  private static final String FRAG="precision mediump float; varying vec2 uv; uniform sampler2D tex; uniform float dx; uniform float dy; uniform float amount; void main(){vec4 c=texture2D(tex,uv); vec3 n=texture2D(tex,uv+vec2(0.0,dy)).rgb; vec3 s=texture2D(tex,uv-vec2(0.0,dy)).rgb; vec3 e=texture2D(tex,uv+vec2(dx,0.0)).rgb; vec3 w=texture2D(tex,uv-vec2(dx,0.0)).rgb; vec3 lo=min(c.rgb,min(min(n,s),min(e,w))); vec3 hi=max(c.rgb,max(max(n,s),max(e,w))); vec3 range=hi-lo; vec3 detail=c.rgb-(n+s+e+w)*0.25; vec3 gain=amount*(1.0-0.5*range); gl_FragColor=vec4(clamp(c.rgb+gain*detail, max(vec3(0.0),lo-0.1*range),min(vec3(1.0),hi+0.1*range)),c.a);}";
  Shader(boolean hdr,float strength) throws VideoFrameProcessingException {super(hdr,1);this.strength=strength;try{program=new GlProgram(VERT,FRAG);}catch(GlUtil.GlException e){throw new VideoFrameProcessingException(e);}}
  @Override public Size configure(int inputWidth,int inputHeight){width=inputWidth;height=inputHeight;return new Size(width,height);}
  @Override public void drawFrame(int inputTexId,long presentationTimeUs) throws VideoFrameProcessingException {try{program.use();program.setBufferAttribute("aPosition",new float[]{-1,-1,0,1,1,-1,0,1,-1,1,0,1,1,1,0,1},4);program.setSamplerTexIdUniform("tex",inputTexId,0);program.setFloatUniform("dx",1f/width);program.setFloatUniform("dy",1f/height);program.setFloatUniform("amount",strength);program.bindAttributesAndUniforms();GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);GlUtil.checkGlError();}catch(GlUtil.GlException e){throw new VideoFrameProcessingException(e);}}
  @Override public void release() throws VideoFrameProcessingException {super.release();try{program.delete();}catch(GlUtil.GlException e){throw new VideoFrameProcessingException(e);}}
 }
}
