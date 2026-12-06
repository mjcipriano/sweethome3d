/*
 * AssistantModelInspector.java 13 Nov 2026
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package com.eteks.sweethome3d.swing;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.media.j3d.BoundingBox;
import javax.media.j3d.BranchGroup;
import javax.media.j3d.Group;
import javax.media.j3d.Node;
import javax.media.j3d.Transform3D;
import javax.media.j3d.TransformGroup;
import javax.vecmath.Matrix3f;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;

import com.eteks.sweethome3d.j3d.ModelManager;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.HomeMaterial;
import com.eteks.sweethome3d.model.Transformation;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;

/**
 * Reads in 3D models what the commands of the assistant need: the names of
 * their materials, and the leaves of doors and windows that turn on hinges.
 * @author Sweet Home 3D
 */
public class AssistantModelInspector implements AssistantCommandExecutor.ModelInspector {
  private static BranchGroup load(Content model) throws IOException {
    final BranchGroup [] modelRoot = new BranchGroup [1];
    final Exception [] error = new Exception [1];
    try {
      ModelManager.getInstance().loadModel(model, true, new ModelManager.ModelObserver() {
          public void modelUpdated(BranchGroup root) {
            modelRoot [0] = root;
          }

          public void modelError(Exception ex) {
            error [0] = ex;
          }
        });
    } catch (LinkageError ex) {
      throw new IOException("the 3D libraries aren't available");
    }
    if (error [0] != null || modelRoot [0] == null) {
      throw new IOException("the model can't be read"
          + (error [0] != null && error [0].getMessage() != null ? ": " + error [0].getMessage() : ""));
    }
    return modelRoot [0];
  }

  public byte [] tintImage(Content image, Integer tint, float brightness) throws IOException {
    java.io.InputStream in = image.openStream();
    java.awt.image.BufferedImage source;
    try {
      source = javax.imageio.ImageIO.read(in);
    } finally {
      in.close();
    }
    if (source == null) {
      throw new IOException("the image of the texture can't be read");
    }
    int width = source.getWidth();
    int height = source.getHeight();
    java.awt.image.BufferedImage tinted = new java.awt.image.BufferedImage(width, height,
        source.getColorModel().hasAlpha() ? java.awt.image.BufferedImage.TYPE_INT_ARGB : java.awt.image.BufferedImage.TYPE_INT_RGB);
    float red = (tint != null ? ((tint.intValue() >> 16) & 0xFF) / 255f : 1) * brightness;
    float green = (tint != null ? ((tint.intValue() >> 8) & 0xFF) / 255f : 1) * brightness;
    float blue = (tint != null ? (tint.intValue() & 0xFF) / 255f : 1) * brightness;
    int [] row = new int [width];
    for (int y = 0; y < height; y++) {
      source.getRGB(0, y, width, 1, row, 0, width);
      for (int x = 0; x < width; x++) {
        int pixel = row [x];
        int r = Math.min(255, Math.round(((pixel >> 16) & 0xFF) * red));
        int g = Math.min(255, Math.round(((pixel >> 8) & 0xFF) * green));
        int b = Math.min(255, Math.round((pixel & 0xFF) * blue));
        row [x] = (pixel & 0xFF000000) | (r << 16) | (g << 8) | b;
      }
      tinted.setRGB(0, y, width, 1, row, 0, width);
    }
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    javax.imageio.ImageIO.write(tinted, "png", out);
    return out.toByteArray();
  }

  public List<String> getMaterialNames(Content model) throws IOException {
    List<String> names = new ArrayList<String>();
    for (HomeMaterial material : ModelManager.getInstance().getMaterials(load(model))) {
      names.add(material.getName());
    }
    return names;
  }

  public List<AssistantCommandExecutor.ModelPart> getParts(Content model, float [][] modelRotation) throws IOException {
    BranchGroup root = load(model);
    List<AssistantCommandExecutor.ModelPart> parts = new ArrayList<AssistantCommandExecutor.ModelPart>();
    try {
      Transform3D transform = ModelManager.getInstance().getNormalizedTransform(root, modelRotation, 1);
      collectParts(root, transform, parts);
    } catch (RuntimeException ex) {
      throw new IOException("the shapes of the model can't be read");
    }
    return parts;
  }

  private static void collectParts(Node node, Transform3D parentTransform, List<AssistantCommandExecutor.ModelPart> parts) {
    if (node instanceof Group) {
      if (node instanceof TransformGroup) {
        Transform3D transform = new Transform3D();
        ((TransformGroup)node).getTransform(transform);
        Transform3D product = new Transform3D(parentTransform);
        product.mul(transform);
        parentTransform = product;
      }
      Group group = (Group)node;
      for (int i = 0; i < group.numChildren(); i++) {
        collectParts((Node)group.getChild(i), parentTransform, parts);
      }
    } else if (node instanceof javax.media.j3d.Link) {
      collectParts(((javax.media.j3d.Link)node).getSharedGroup(), parentTransform, parts);
    } else if (node instanceof javax.media.j3d.Shape3D) {
      javax.media.j3d.Shape3D shape = (javax.media.j3d.Shape3D)node;
      String material = null;
      if (shape.getAppearance() != null) {
        try {
          material = shape.getAppearance().getName();
        } catch (NoSuchMethodError ex) {
          // No name with Java 3D < 1.4
        }
      }
      FloatList triangles = new FloatList();
      for (int i = 0; i < shape.numGeometries(); i++) {
        if (shape.getGeometry(i) instanceof javax.media.j3d.GeometryArray) {
          addTriangles((javax.media.j3d.GeometryArray)shape.getGeometry(i), parentTransform, triangles);
        }
      }
      if (triangles.size > 0) {
        parts.add(new AssistantCommandExecutor.ModelPart(shape.getUserData() instanceof String ? (String)shape.getUserData() : null,
            material, java.util.Arrays.copyOf(triangles.values, triangles.size)));
      }
    }
  }

  private static final class FloatList {
    float [] values = new float [900];
    int      size;

    void add(float [] vertices, int index1, int index2, int index3) {
      if (this.size + 9 > this.values.length) {
        this.values = java.util.Arrays.copyOf(this.values, this.values.length * 2);
      }
      for (int index : new int [] {index1, index2, index3}) {
        if (index < 0 || index * 3 + 2 >= vertices.length) {
          return;
        }
      }
      for (int index : new int [] {index1, index2, index3}) {
        this.values [this.size++] = vertices [index * 3];
        this.values [this.size++] = vertices [index * 3 + 1];
        this.values [this.size++] = vertices [index * 3 + 2];
      }
    }
  }

  /**
   * Adds the triangles of a geometry, once transformed.
   */
  private static void addTriangles(javax.media.j3d.GeometryArray geometryArray, Transform3D transform, FloatList triangles) {
    int vertexCount = geometryArray.getVertexCount();
    float [] vertices = new float [vertexCount * 3];
    javax.vecmath.Point3f vertex = new javax.vecmath.Point3f();
    int format = geometryArray.getVertexFormat();
    if ((format & javax.media.j3d.GeometryArray.BY_REFERENCE) != 0) {
      if ((format & javax.media.j3d.GeometryArray.INTERLEAVED) != 0) {
        float [] vertexData = geometryArray.getInterleavedVertices();
        int vertexSize = vertexData.length / vertexCount;
        for (int index = 0, i = vertexSize - 3; index < vertexCount; index++, i += vertexSize) {
          vertex.set(vertexData [i], vertexData [i + 1], vertexData [i + 2]);
          transform.transform(vertex);
          vertices [index * 3] = vertex.x;
          vertices [index * 3 + 1] = vertex.y;
          vertices [index * 3 + 2] = vertex.z;
        }
      } else {
        float [] coordinates = geometryArray.getCoordRefFloat();
        if (coordinates == null) {
          return;
        }
        for (int index = 0; index < vertexCount; index++) {
          vertex.set(coordinates [index * 3], coordinates [index * 3 + 1], coordinates [index * 3 + 2]);
          transform.transform(vertex);
          vertices [index * 3] = vertex.x;
          vertices [index * 3 + 1] = vertex.y;
          vertices [index * 3 + 2] = vertex.z;
        }
      }
    } else {
      for (int index = 0; index < vertexCount; index++) {
        geometryArray.getCoordinate(index, vertex);
        transform.transform(vertex);
        vertices [index * 3] = vertex.x;
        vertices [index * 3 + 1] = vertex.y;
        vertices [index * 3 + 2] = vertex.z;
      }
    }
    // The indices of the corners, in the order of the geometry
    int [] indices;
    int [] stripCounts = null;
    if (geometryArray instanceof javax.media.j3d.IndexedGeometryArray) {
      javax.media.j3d.IndexedGeometryArray indexed = (javax.media.j3d.IndexedGeometryArray)geometryArray;
      indices = new int [indexed.getIndexCount()];
      for (int i = 0; i < indices.length; i++) {
        indices [i] = indexed.getCoordinateIndex(i);
      }
      if (indexed instanceof javax.media.j3d.IndexedGeometryStripArray) {
        stripCounts = new int [((javax.media.j3d.IndexedGeometryStripArray)indexed).getNumStrips()];
        ((javax.media.j3d.IndexedGeometryStripArray)indexed).getStripIndexCounts(stripCounts);
      }
    } else {
      indices = new int [vertexCount];
      for (int i = 0; i < indices.length; i++) {
        indices [i] = i;
      }
      if (geometryArray instanceof javax.media.j3d.GeometryStripArray) {
        stripCounts = new int [((javax.media.j3d.GeometryStripArray)geometryArray).getNumStrips()];
        ((javax.media.j3d.GeometryStripArray)geometryArray).getStripVertexCounts(stripCounts);
      }
    }
    if (geometryArray instanceof javax.media.j3d.TriangleArray || geometryArray instanceof javax.media.j3d.IndexedTriangleArray) {
      for (int i = 0; i + 2 < indices.length; i += 3) {
        triangles.add(vertices, indices [i], indices [i + 1], indices [i + 2]);
      }
    } else if (geometryArray instanceof javax.media.j3d.QuadArray || geometryArray instanceof javax.media.j3d.IndexedQuadArray) {
      for (int i = 0; i + 3 < indices.length; i += 4) {
        triangles.add(vertices, indices [i], indices [i + 1], indices [i + 2]);
        triangles.add(vertices, indices [i], indices [i + 2], indices [i + 3]);
      }
    } else if (stripCounts != null) {
      boolean strip = geometryArray instanceof javax.media.j3d.TriangleStripArray
          || geometryArray instanceof javax.media.j3d.IndexedTriangleStripArray;
      boolean fan = geometryArray instanceof javax.media.j3d.TriangleFanArray
          || geometryArray instanceof javax.media.j3d.IndexedTriangleFanArray;
      int first = 0;
      for (int count : stripCounts) {
        for (int i = first, j = 0; i + 2 < first + count && i + 2 < indices.length; i++, j++) {
          if (strip) {
            // The corners of odd triangles are in reverse order
            triangles.add(vertices, indices [i], indices [j % 2 == 0 ? i + 1 : i + 2], indices [j % 2 == 0 ? i + 2 : i + 1]);
          } else if (fan) {
            triangles.add(vertices, indices [first], indices [i + 1], indices [i + 2]);
          }
        }
        first += count;
      }
    }
  }

  private static void collect(Node node, String prefix, List<Node> nodes) {
    if (node.getUserData() instanceof String && ((String)node.getUserData()).startsWith(prefix)
        && !((String)node.getUserData()).endsWith(ModelManager.DEFORMABLE_TRANSFORM_GROUP_SUFFIX)) {
      nodes.add(node);
    } else if (node instanceof Group) {
      Group group = (Group)node;
      for (int i = 0; i < group.numChildren(); i++) {
        collect((Node)group.getChild(i), prefix, nodes);
      }
    }
  }

  private static TransformGroup findTransformGroup(Node node, String userData) {
    if (node instanceof TransformGroup && userData.equals(node.getUserData())) {
      return (TransformGroup)node;
    } else if (node instanceof Group) {
      Group group = (Group)node;
      for (int i = 0; i < group.numChildren(); i++) {
        TransformGroup found = findTransformGroup((Node)group.getChild(i), userData);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static double [] getBounds(List<Node> nodes) {
    double [] bounds = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
                        Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
    for (Node node : nodes) {
      try {
        BoundingBox box = ModelManager.getInstance().getBounds(node);
        Point3d lower = new Point3d();
        Point3d upper = new Point3d();
        box.getLower(lower);
        box.getUpper(upper);
        bounds [0] = Math.min(bounds [0], lower.x);
        bounds [1] = Math.min(bounds [1], lower.y);
        bounds [2] = Math.min(bounds [2], lower.z);
        bounds [3] = Math.max(bounds [3], upper.x);
        bounds [4] = Math.max(bounds [4], upper.y);
        bounds [5] = Math.max(bounds [5], upper.z);
      } catch (IllegalArgumentException ex) {
        // A node without geometry
      }
    }
    return bounds [0] == Double.POSITIVE_INFINITY ? null : bounds;
  }

  private static float [] getModelBounds(BranchGroup root, float [][] modelRotation) {
    Transform3D rotation = new Transform3D();
    if (modelRotation != null) {
      rotation.setRotation(new Matrix3f(modelRotation [0][0], modelRotation [0][1], modelRotation [0][2],
          modelRotation [1][0], modelRotation [1][1], modelRotation [1][2],
          modelRotation [2][0], modelRotation [2][1], modelRotation [2][2]));
    }
    BoundingBox box = ModelManager.getInstance().getBounds(root, rotation);
    Point3d lower = new Point3d();
    Point3d upper = new Point3d();
    box.getLower(lower);
    box.getUpper(upper);
    return new float [] {(float)lower.x, (float)lower.y, (float)lower.z, (float)upper.x, (float)upper.y, (float)upper.z};
  }

  private static void apply(BranchGroup root, Transformation [] transformations) {
    if (transformations != null) {
      for (Transformation transformation : transformations) {
        TransformGroup group = findTransformGroup(root,
            transformation.getName() + ModelManager.DEFORMABLE_TRANSFORM_GROUP_SUFFIX);
        if (group != null) {
          float [][] matrix = transformation.getMatrix();
          group.setTransform(new Transform3D(new float [] {
              matrix [0][0], matrix [0][1], matrix [0][2], matrix [0][3],
              matrix [1][0], matrix [1][1], matrix [1][2], matrix [1][3],
              matrix [2][0], matrix [2][1], matrix [2][2], matrix [2][3], 0, 0, 0, 1}));
        }
      }
    }
  }

  public AssistantCommandExecutor.ModelOpening getOpening(Content model, float [][] modelRotation,
                                                           Transformation [] currentTransformations,
                                                           float angle) throws IOException {
    AssistantCommandExecutor.ModelOpening opening = new AssistantCommandExecutor.ModelOpening();
    // The size of the model as it is now
    BranchGroup currentRoot = load(model);
    apply(currentRoot, currentTransformations);
    opening.currentBounds = getModelBounds(currentRoot, modelRotation);

    BranchGroup root = load(model);
    Map<String, Transformation> transformations = new TreeMap<String, Transformation>();
    if (currentTransformations != null) {
      for (Transformation transformation : currentTransformations) {
        // What isn't a leaf on hinges keeps its place
        if (!transformation.getName().startsWith(ModelManager.HINGE_PREFIX)) {
          transformations.put(transformation.getName(), transformation);
        }
      }
    }
    for (int i = 1; i < 20; i++) {
      String name = ModelManager.HINGE_PREFIX + i;
      TransformGroup group = findTransformGroup(root, name + ModelManager.DEFORMABLE_TRANSFORM_GROUP_SUFFIX);
      if (group == null) {
        break;
      }
      List<Node> hinges = new ArrayList<Node>();
      // The hinges are named sweethome3d_hinge_1, or sweethome3d_hinge_1_2 when there are several
      collect(root, name, hinges);
      for (int j = hinges.size() - 1; j >= 0; j--) {
        String hingeName = (String)hinges.get(j).getUserData();
        if (hingeName.length() > name.length() && Character.isDigit(hingeName.charAt(name.length()))) {
          hinges.remove(j);
        }
      }
      double [] hingeBounds = getBounds(hinges);
      List<Node> leaves = new ArrayList<Node>();
      leaves.add(group);
      double [] leafBounds = getBounds(leaves);
      if (hingeBounds == null || leafBounds == null) {
        continue;
      }
      opening.hingeCount++;
      if (Math.abs(angle) < 0.01f) {
        continue;
      }
      double [] center = {(hingeBounds [0] + hingeBounds [3]) / 2, (hingeBounds [1] + hingeBounds [4]) / 2,
                          (hingeBounds [2] + hingeBounds [5]) / 2};
      double [] leafCenter = {(leafBounds [0] + leafBounds [3]) / 2, (leafBounds [1] + leafBounds [4]) / 2,
                              (leafBounds [2] + leafBounds [5]) / 2};
      double [] size = {hingeBounds [3] - hingeBounds [0], hingeBounds [4] - hingeBounds [1], hingeBounds [5] - hingeBounds [2]};
      // The leaf turns around the longest side of its hinges
      int axis = size [1] >= size [0] && size [1] >= size [2] ? 1 : size [0] >= size [2] ? 0 : 2;
      Transform3D rotation = new Transform3D();
      double radians = Math.toRadians(angle);
      if (axis == 1) {
        // Two leaves that face each other turn in opposite directions
        rotation.rotY(leafCenter [0] >= center [0] ? radians : -radians);
      } else if (axis == 0) {
        rotation.rotX(leafCenter [1] <= center [1] ? radians : -radians);
      } else {
        rotation.rotZ(leafCenter [0] >= center [0] ? radians : -radians);
      }
      Transform3D toOrigin = new Transform3D();
      toOrigin.setTranslation(new Vector3d(-center [0], -center [1], -center [2]));
      Transform3D fromOrigin = new Transform3D();
      fromOrigin.setTranslation(new Vector3d(center [0], center [1], center [2]));
      Transform3D transform = new Transform3D();
      transform.mul(fromOrigin, rotation);
      transform.mul(toOrigin);
      float [] matrix = new float [16];
      transform.get(matrix);
      transformations.put(name, new Transformation(name, new float [][] {
          {matrix [0], matrix [1], matrix [2], matrix [3]},
          {matrix [4], matrix [5], matrix [6], matrix [7]},
          {matrix [8], matrix [9], matrix [10], matrix [11]}}));
    }
    opening.railCount = findTransformGroup(root, ModelManager.RAIL_PREFIX + 1 + ModelManager.DEFORMABLE_TRANSFORM_GROUP_SUFFIX) != null ? 1 : 0;
    opening.transformations = transformations.isEmpty() ? null
        : transformations.values().toArray(new Transformation [transformations.size()]);
    apply(root, opening.transformations);
    opening.newBounds = getModelBounds(root, modelRotation);
    return opening;
  }

  // ---- Joints: hinges and rails set one by one ----

  /**
   * A hinge or a rail of a model: where it is and the part it moves.
   */
  private static final class Joint {
    String    name;            // hinge_N or rail_N
    String    transformation;  // The name of its transformation
    boolean   hinge;
    int       axis;
    double [] center;
    double    sign;
  }

  /**
   * Returns the hinges and the rails of a model. A part turns around the longest side of its hinges,
   * and slides along the longest side of its rail.
   */
  private static List<Joint> findJoints(BranchGroup root) {
    List<Joint> joints = new ArrayList<Joint>();
    for (int kind = 0; kind < 2; kind++) {
      String prefix = kind == 0 ? ModelManager.HINGE_PREFIX : ModelManager.RAIL_PREFIX;
      for (int i = 1; i < 40; i++) {
        String name = prefix + i;
        TransformGroup group = findTransformGroup(root, name + ModelManager.DEFORMABLE_TRANSFORM_GROUP_SUFFIX);
        if (group == null) {
          break;
        }
        List<Node> supports = new ArrayList<Node>();
        collect(root, name, supports);
        for (int j = supports.size() - 1; j >= 0; j--) {
          String supportName = (String)supports.get(j).getUserData();
          if (supportName.length() > name.length() && Character.isDigit(supportName.charAt(name.length()))) {
            supports.remove(j);
          }
        }
        if (supports.isEmpty() && kind == 1) {
          // The parts of a model with one rail slide along it
          collect(root, ModelManager.UNIQUE_RAIL_PREFIX, supports);
        }
        double [] supportBounds = getBounds(supports);
        List<Node> parts = new ArrayList<Node>();
        parts.add(group);
        double [] partBounds = getBounds(parts);
        if (supportBounds == null || partBounds == null) {
          continue;
        }
        Joint joint = new Joint();
        joint.hinge = kind == 0;
        joint.name = (joint.hinge ? "hinge_" : "rail_") + i;
        joint.transformation = name;
        joint.center = new double [] {(supportBounds [0] + supportBounds [3]) / 2, (supportBounds [1] + supportBounds [4]) / 2,
                                      (supportBounds [2] + supportBounds [5]) / 2};
        double [] partCenter = {(partBounds [0] + partBounds [3]) / 2, (partBounds [1] + partBounds [4]) / 2,
                                (partBounds [2] + partBounds [5]) / 2};
        double [] size = {supportBounds [3] - supportBounds [0], supportBounds [4] - supportBounds [1],
                          supportBounds [5] - supportBounds [2]};
        joint.axis = size [1] >= size [0] && size [1] >= size [2] ? 1 : size [0] >= size [2] ? 0 : 2;
        if (joint.hinge) {
          // The same directions as the leaves that getOpening turns: two leaves that face each other open in opposite ways
          joint.sign = joint.axis == 1 ? (partCenter [0] >= joint.center [0] ? 1 : -1)
              : joint.axis == 0 ? (partCenter [1] <= joint.center [1] ? 1 : -1)
              : (partCenter [0] >= joint.center [0] ? 1 : -1);
        } else {
          // A positive distance moves the part toward the far end of its rail
          joint.sign = joint.center [joint.axis] >= partCenter [joint.axis] ? 1 : -1;
        }
        joints.add(joint);
      }
    }
    return joints;
  }

  private static Transformation createTransformation(Joint joint, float value) {
    Transform3D transform = new Transform3D();
    if (joint.hinge) {
      Transform3D rotation = new Transform3D();
      double radians = Math.toRadians(value) * joint.sign;
      if (joint.axis == 1) {
        rotation.rotY(radians);
      } else if (joint.axis == 0) {
        rotation.rotX(radians);
      } else {
        rotation.rotZ(radians);
      }
      Transform3D toOrigin = new Transform3D();
      toOrigin.setTranslation(new Vector3d(-joint.center [0], -joint.center [1], -joint.center [2]));
      Transform3D fromOrigin = new Transform3D();
      fromOrigin.setTranslation(new Vector3d(joint.center [0], joint.center [1], joint.center [2]));
      transform.mul(fromOrigin, rotation);
      transform.mul(toOrigin);
    } else {
      double [] translation = new double [3];
      translation [joint.axis] = value * joint.sign;
      transform.setTranslation(new Vector3d(translation [0], translation [1], translation [2]));
    }
    float [] matrix = new float [16];
    transform.get(matrix);
    return new Transformation(joint.transformation, new float [][] {
        {matrix [0], matrix [1], matrix [2], matrix [3]},
        {matrix [4], matrix [5], matrix [6], matrix [7]},
        {matrix [8], matrix [9], matrix [10], matrix [11]}});
  }

  /**
   * Returns the angle of a hinge in degrees or the distance of a rail that a transformation gives.
   */
  private static float getValue(Joint joint, Transformation transformation) {
    if (transformation == null) {
      return 0;
    }
    float [][] matrix = transformation.getMatrix();
    double value;
    if (!joint.hinge) {
      value = matrix [joint.axis][3];
    } else if (joint.axis == 1) {
      value = Math.toDegrees(Math.atan2(matrix [0][2], matrix [0][0]));
    } else if (joint.axis == 0) {
      value = Math.toDegrees(Math.atan2(matrix [2][1], matrix [1][1]));
    } else {
      value = Math.toDegrees(Math.atan2(matrix [1][0], matrix [0][0]));
    }
    value *= joint.sign;
    return (float)(Math.round(value * 100) / 100.);
  }

  private static Transformation find(Transformation [] transformations, String name) {
    if (transformations != null) {
      for (Transformation transformation : transformations) {
        if (transformation.getName().equals(name)) {
          return transformation;
        }
      }
    }
    return null;
  }

  public List<AssistantCommandExecutor.ModelJoint> getJoints(Content model, float [][] modelRotation,
                                                             Transformation [] currentTransformations) throws IOException {
    List<AssistantCommandExecutor.ModelJoint> joints = new ArrayList<AssistantCommandExecutor.ModelJoint>();
    for (Joint joint : findJoints(load(model))) {
      joints.add(new AssistantCommandExecutor.ModelJoint(joint.name, getValue(joint, find(currentTransformations, joint.transformation))));
    }
    return joints;
  }

  public AssistantCommandExecutor.ModelPose getPose(Content model, float [][] modelRotation,
                                                    Transformation [] currentTransformations,
                                                    Map<String, Float> values) throws IOException {
    AssistantCommandExecutor.ModelPose pose = new AssistantCommandExecutor.ModelPose();
    pose.restBounds = getModelBounds(load(model), modelRotation);
    BranchGroup currentRoot = load(model);
    apply(currentRoot, currentTransformations);
    pose.currentBounds = getModelBounds(currentRoot, modelRotation);

    BranchGroup root = load(model);
    List<Joint> joints = findJoints(root);
    Map<String, Transformation> transformations = new TreeMap<String, Transformation>();
    if (currentTransformations != null) {
      for (Transformation transformation : currentTransformations) {
        transformations.put(transformation.getName(), transformation);
      }
    }
    List<String> known = new ArrayList<String>();
    for (Joint joint : joints) {
      known.add(joint.name);
      pose.hingeCount += joint.hinge ? 1 : 0;
      pose.railCount += joint.hinge ? 0 : 1;
      Float value = values.get(joint.name);
      if (value != null) {
        if (Math.abs(value.floatValue()) < 0.005f) {
          transformations.remove(joint.transformation);
        } else {
          transformations.put(joint.transformation, createTransformation(joint, value.floatValue()));
        }
      }
      pose.joints.add(new AssistantCommandExecutor.ModelJoint(joint.name,
          value != null ? value.floatValue() : getValue(joint, transformations.get(joint.transformation))));
    }
    for (String name : values.keySet()) {
      if (!known.contains(name)) {
        pose.unknownJoints.add(name);
      }
    }
    pose.transformations = transformations.isEmpty() ? null
        : transformations.values().toArray(new Transformation [transformations.size()]);
    apply(root, pose.transformations);
    pose.newBounds = getModelBounds(root, modelRotation);
    return pose;
  }
}
