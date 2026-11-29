/*
 * AssistantModelJointsTest.java 29 nov. 2026
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */
package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultFurnitureCatalog;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.swing.AssistantModelInspector;
import com.eteks.sweethome3d.tools.ResourceURLContent;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;

/**
 * Tests the hinges and the rails read in the models of the furniture catalog: each joint set to its own
 * value is at this value, and the other ones keep their place.
 * @author Sweet Home 3D contributors
 */
public class AssistantModelJointsTest {
  @Before
  public void setUp() {
    TestUtilities.assume3DIsAvailable();
  }

  private static Content getModel(String name) {
    return new ResourceURLContent(DefaultFurnitureCatalog.class, "resources/" + name);
  }

  private static float getValue(List<AssistantCommandExecutor.ModelJoint> joints, String name) {
    for (AssistantCommandExecutor.ModelJoint joint : joints) {
      if (joint.name.equals(name)) {
        return joint.value;
      }
    }
    throw new AssertionError("No joint " + name);
  }

  @Test
  public void testTwoHingesAtDifferentAngles() throws Exception {
    AssistantModelInspector inspector = new AssistantModelInspector();
    Content model = getModel("doubleFrenchWindow126x200.obj");
    List<AssistantCommandExecutor.ModelJoint> joints = inspector.getJoints(model, null, null);
    assertEquals(2, joints.size());
    assertEquals("hinge_1", joints.get(0).name);
    assertEquals("hinge_2", joints.get(1).name);
    assertEquals(0, joints.get(0).value, 0);

    Map<String, Float> values = new LinkedHashMap<String, Float>();
    values.put("hinge_1", Float.valueOf(90));
    values.put("hinge_2", Float.valueOf(25));
    values.put("hinge_7", Float.valueOf(10));
    AssistantCommandExecutor.ModelPose pose = inspector.getPose(model, null, null, values);
    assertEquals(2, pose.hingeCount);
    assertEquals(java.util.Arrays.asList("hinge_7"), pose.unknownJoints);
    assertNotNull(pose.transformations);
    assertEquals(2, pose.transformations.length);
    // The angles read back in the transformations are the ones asked
    joints = inspector.getJoints(model, null, pose.transformations);
    assertEquals(90, getValue(joints, "hinge_1"), 0.02f);
    assertEquals(25, getValue(joints, "hinge_2"), 0.02f);
    // Open leaves make the model deeper
    float restDepth = pose.restBounds [5] - pose.restBounds [2];
    assertTrue(java.util.Arrays.toString(pose.restBounds) + " " + java.util.Arrays.toString(pose.newBounds),
        pose.newBounds [5] - pose.newBounds [2] > restDepth * 1.5f);
    assertEquals(restDepth, pose.currentBounds [5] - pose.currentBounds [2], 1E-4f);

    // One hinge changed: the other one keeps its angle; 0 puts a leaf back
    values.clear();
    values.put("hinge_2", Float.valueOf(-40));
    AssistantCommandExecutor.ModelPose second = inspector.getPose(model, null, pose.transformations, values);
    joints = inspector.getJoints(model, null, second.transformations);
    assertEquals(90, getValue(joints, "hinge_1"), 0.02f);
    assertEquals(-40, getValue(joints, "hinge_2"), 0.02f);
    values.clear();
    values.put("hinge_1", Float.valueOf(0));
    values.put("hinge_2", Float.valueOf(0));
    AssistantCommandExecutor.ModelPose closed = inspector.getPose(model, null, second.transformations, values);
    assertNull(closed.transformations);
    assertEquals(restDepth, closed.newBounds [5] - closed.newBounds [2], 1E-4f);
    // The same leaves as the ones open_door turns, by the same angle
    AssistantCommandExecutor.ModelOpening opening = inspector.getOpening(model, null, null, 90);
    values.put("hinge_1", Float.valueOf(90));
    values.put("hinge_2", Float.valueOf(90));
    AssistantCommandExecutor.ModelPose open = inspector.getPose(model, null, null, values);
    for (int i = 0; i < 6; i++) {
      assertEquals(opening.newBounds [i], open.newBounds [i], 1E-3f);
    }
  }

  @Test
  public void testRails() throws Exception {
    AssistantModelInspector inspector = new AssistantModelInspector();
    Content model = getModel("chest.obj");
    List<AssistantCommandExecutor.ModelJoint> joints = inspector.getJoints(model, null, null);
    assertTrue(String.valueOf(joints.size()), joints.size() >= 2);
    assertEquals("rail_1", joints.get(0).name);
    Map<String, Float> values = new LinkedHashMap<String, Float>();
    values.put("rail_1", Float.valueOf(0.2f));
    values.put("rail_2", Float.valueOf(0.1f));
    AssistantCommandExecutor.ModelPose pose = inspector.getPose(model, null, null, values);
    assertTrue(pose.railCount >= 2);
    joints = inspector.getJoints(model, null, pose.transformations);
    assertEquals(0.2f, getValue(joints, "rail_1"), 0.011f);
    assertEquals(0.1f, getValue(joints, "rail_2"), 0.011f);
    // A drawer pulled out makes the model larger
    float [] rest = pose.restBounds;
    float [] moved = pose.newBounds;
    float growth = 0;
    for (int i = 0; i < 3; i++) {
      growth += (moved [i + 3] - moved [i]) - (rest [i + 3] - rest [i]);
    }
    assertTrue(String.valueOf(growth), growth > 0.05f);
  }
}
