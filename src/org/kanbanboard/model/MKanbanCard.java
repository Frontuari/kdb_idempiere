/**********************************************************************
 * This file is part of iDempiere ERP Open Source                      *
 * http://www.idempiere.org                                            *
 *                                                                     *
 * Copyright (C) Contributors                                          *
 *                                                                     *
 * This program is free software; you can redistribute it and/or       *
 * modify it under the terms of the GNU General Public License         *
 * as published by the Free Software Foundation; either version 2      *
 * of the License, or (at your option) any later version.              *
 *                                                                     *
 * This program is distributed in the hope that it will be useful,     *
 * but WITHOUT ANY WARRANTY; without even the implied warranty of      *
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the        *
 * GNU General Public License for more details.                        *
 *                                                                     *
 * You should have received a copy of the GNU General Public License   *
 * along with this program; if not, write to the Free Software         *
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,          *
 * MA 02110-1301, USA.                                                 *
 *                                                                     *
 * Contributors:                                                       *
 * - Diego Ruiz - Universidad Distrital Francisco Jose de Caldas       *
 **********************************************************************/

package org.kanbanboard.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.compiere.model.MColumn;
import org.compiere.model.MRefList;
import org.compiere.model.MTable;
import org.compiere.model.PO;
import org.compiere.print.MPrintColor;
import org.compiere.process.DocAction;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.DisplayType;
import org.compiere.util.Env;
import org.compiere.util.Msg;
import org.compiere.util.Util;

public class MKanbanCard {

	/**	Logger							*/
	protected transient CLogger	log = CLogger.getCLogger (getClass());

	/** Standard numeric columns checked in order for explicit card completion percentage (0..100). */
	private static final String[] PROGRESS_COLUMNS = {
			"Probability", "CompletionPct", "PercentComplete", "Progress", "KDB_Progress"
	};

	/** Optional HTML data attribute override for custom SQL-driven completion percentage. */
	private static final Pattern DATA_PROGRESS_PATTERN = Pattern.compile(
			"data-kdb-progress\\s*=\\s*[\"']\\s*(\\d+(?:\\.\\d+)?)\\s*[\"']", Pattern.CASE_INSENSITIVE);

	private int 		  recordId;
	private MKanbanBoard  kanbanBoard;
	private MKanbanStatus belongingStatus;
	private String        swimlaneValue;
	private String 	      priorityColumnName;
	private BigDecimal 	  priorityValue;

	private PO			  m_po           = null;
	private String 		  kanbanCardText = null;
	private boolean		  isQueued       = false;
	
	private String        textColor      = null;
	private String        cardColor      = null;
	private String        statusChangeMessage = null;

	public BigDecimal getPriorityValue() {
		return priorityValue;
	}

	public PO getM_po() {
		return m_po;
	}

	public void setM_po(PO m_po) {
		this.m_po = m_po;
	}

	public void setKanbanCardText(String kanbanCardText) {
		this.kanbanCardText = kanbanCardText;
	}

	public void setPriorityValue(BigDecimal priorityValue) {
		this.priorityValue = priorityValue;
	}

	public MKanbanStatus getBelongingStatus() {
		return belongingStatus;
	}

	public void setBelongingStatus(MKanbanStatus belongingStatus) {
		this.belongingStatus = belongingStatus;
	}

	public int getRecordID() {
		return recordId;
	}

	public void setRecordId(int name) {
		this.recordId = name;
	}

	public String getStatusChangeMessage() {
		return statusChangeMessage;
	}

	public boolean isQueued() {
		return isQueued;
	}

	public void setQueued(boolean isQueued) {
		this.isQueued = isQueued;
	}

	public MKanbanCard(int cardRecord) {
		recordId = cardRecord;
	}

	public MKanbanCard(int cardRecord, MKanbanStatus status) {
		recordId = cardRecord;
		belongingStatus=status;
		kanbanBoard=belongingStatus.getKanbanBoard();
		priorityColumnName = kanbanBoard.getKDB_PrioritySQL();
		m_po = kanbanBoard.getTable().getPO(recordId, null);
	}

	public boolean changeStatus(String statusColumn, String newStatusValue) {

		if (m_po == null)
			return false;
		boolean success=true;

		if (kanbanBoard.isDocActionKanbanBoard()) {
			DocumentStatusController statusController = new DocumentStatusController(m_po);
			success = statusController.changeDocStatus(newStatusValue);
			statusChangeMessage = statusController.getErrorMessage();
		} else {
			if (m_po instanceof DocAction && m_po.get_ColumnIndex("DocAction") >= 0) {
				String docStatus = ((DocAction) m_po).getDocStatus();
				MColumn col = MColumn.get(Env.getCtx(), m_po.get_TableName(), statusColumn);
				if ((DocAction.STATUS_Completed.equals(docStatus) ||
						DocAction.STATUS_Voided.equals(docStatus) ||
						DocAction.STATUS_Reversed.equals(docStatus) ||
						DocAction.STATUS_Closed.equals(docStatus)) &&
						(col == null || !col.isAlwaysUpdateable())) {
					statusChangeMessage = "KDB_CompletedCard";
					return false;
				}
			}
			success = m_po.set_ValueOfColumnReturningBoolean(statusColumn, newStatusValue);
			m_po.saveEx();
		}
		return success;
	}
	
	public void getPriorityColor() {

		if (priorityValue != null && kanbanBoard.hasPriorityOrder() && kanbanBoard.getPriorityRules().size() > 0) {
			for (MKanbanPriority priorityRule : kanbanBoard.getPriorityRules()) {
				BigDecimal minValue = BigDecimal.valueOf(priorityRule.getMinValue());
				BigDecimal maxValue = BigDecimal.valueOf(priorityRule.getMaxValue());

				if (priorityValue.compareTo(minValue) >= 0 && priorityValue.compareTo(maxValue) <= 0) {
					MPrintColor priorityColor = MPrintColor.get(Env.getCtx(), priorityRule.getKDB_PriorityColor_ID());
					MPrintColor priorityTextColor = MPrintColor.get(Env.getCtx(), priorityRule.getKDB_PriorityTextColor_ID());
					cardColor = priorityColor != null ? priorityColor.getName() : null;
					textColor = priorityTextColor != null ? priorityTextColor.getName() : null;
					break;
				}
			} 
		}
	}
	
	public String getTextColor() {
		if (textColor == null)
			getPriorityColor();
		return textColor;
	}
	
	public String getCardColor() {
		if (cardColor == null)
			getPriorityColor();
		return cardColor;
	}

	public String getKanbanCardText() {
		if (kanbanCardText == null)
			translate();

		String parsedText = parse(kanbanCardText, !kanbanBoard.isHtml());

		if (kanbanBoard.isHtml())
			parsedText = parseHTML(parsedText);

		return parsedText;	
	}
	
	public String getTooltiptext() {
		return parse(translateTooltip(), true);
	}

	/**
	 * 	Translate to BPartner Language
	 */
	private void translate() {
		//	Default if no Translation
		if(kanbanBoard.getKDB_KanbanCard() != null)
			kanbanCardText=kanbanBoard.get_Translation(MKanbanBoard.COLUMNNAME_KDB_KanbanCard);
		else
			kanbanCardText=Integer.toString(recordId);
	}	//	translate
	
	private String translateTooltip() {
		//	Default if no Translation
		if (kanbanBoard.getKDB_CardTooltip() != null)
			return kanbanBoard.get_Translation(MKanbanBoard.COLUMNNAME_KDB_CardTooltip);
		
		return "";		
	}	//	translate

	private String parse(String text, boolean breakLine) {
		if (Util.isEmpty(text))
				return "";

		if (text.indexOf('@') == -1)
			return text;
		//	Parse PO
		text = parse(text, m_po, breakLine);
		return text;
	}	//	parse
	
	private String parseHTML(String text) {

		if (text == null)
			return "";

		StringBuilder sb = new StringBuilder();
		sb.append("<div class=\"kdb-card-html help-content\">\n");
		sb.append(text);
		sb.append("\n</div>");

		return sb.toString();
	} //parseHTML

	/**
	 * Resolve the completion/fulfillment percentage (0..100) for this card to render in the
	 * top progress bar:
	 * <ol>
	 *   <li>Explicit numeric column on the underlying PO ({@code Probability}, {@code CompletionPct},
	 *       {@code PercentComplete}, {@code Progress}, {@code KDB_Progress}).</li>
	 *   <li>Optional {@code data-kdb-progress="NN"} attribute in the rendered HTML template.</li>
	 *   <li>Semantic status / funnel progression derived from the card's Kanban status column.</li>
	 * </ol>
	 *
	 * @return integer percentage in {@code [0, 100]}, or {@code null} if unavailable
	 */
	public Integer getCompletionPercentage() {
		return getCompletionPercentage(null);
	}

	/**
	 * Resolve completion percentage (0..100), optionally inspecting already-rendered card HTML
	 * to avoid re-evaluating card SQL templates twice.
	 *
	 * @param renderedCardContent already-rendered card text/HTML (optional)
	 * @return integer percentage in {@code [0, 100]}, or {@code null} if unavailable
	 */
	public Integer getCompletionPercentage(String renderedCardContent) {
		if (m_po != null) {
			for (String colName : PROGRESS_COLUMNS) {
				int idx = m_po.get_ColumnIndex(colName);
				if (idx >= 0) {
					Object val = m_po.get_Value(idx);
					if (val instanceof BigDecimal bd) {
						return Integer.valueOf(clampPercent(bd));
					} else if (val instanceof Number num) {
						return Integer.valueOf(clampPercent(BigDecimal.valueOf(num.doubleValue())));
					}
				}
			}
		}

		if (!Util.isEmpty(renderedCardContent)) {
			Matcher matcher = DATA_PROGRESS_PATTERN.matcher(renderedCardContent);
			if (matcher.find()) {
				try {
					return Integer.valueOf(clampPercent(new BigDecimal(matcher.group(1))));
				} catch (NumberFormatException e) {
					log.log(Level.FINE, "Ignoring invalid data-kdb-progress value", e);
				}
			}
		}

		return resolveStageCompletionPercentage();
	}

	private Integer resolveStageCompletionPercentage() {
		if (belongingStatus == null) {
			return null;
		}
		if (m_po != null && m_po.get_ColumnIndex("IsWon") >= 0 && m_po.get_ValueAsBoolean("IsWon")) {
			return Integer.valueOf(100);
		}
		if (isNegativeTerminalStatus(belongingStatus)) {
			return Integer.valueOf(0);
		}
		if (isPositiveTerminalStatus(belongingStatus)
				|| (m_po != null && m_po.get_ColumnIndex("IsComplete") >= 0 && m_po.get_ValueAsBoolean("IsComplete"))) {
			return Integer.valueOf(100);
		}

		String statusVal = belongingStatus.getStatusValue();
		if ("IP".equalsIgnoreCase(statusVal)) {
			return Integer.valueOf(50);
		}
		if ("PE".equalsIgnoreCase(statusVal) || "DR".equalsIgnoreCase(statusVal)) {
			return Integer.valueOf(15);
		}

		if (kanbanBoard == null || kanbanBoard.getStatuses() == null || kanbanBoard.getStatuses().isEmpty()) {
			return null;
		}

		List<MKanbanStatus> positiveStages = new ArrayList<>();
		for (MKanbanStatus st : kanbanBoard.getStatuses()) {
			if (st == null || isNegativeTerminalStatus(st) || isUtilityStatus(st)) {
				continue;
			}
			positiveStages.add(st);
		}
		if (positiveStages.isEmpty()) {
			return null;
		}

		int idx = -1;
		for (int i = 0; i < positiveStages.size(); i++) {
			if (positiveStages.get(i).getKDB_KanbanStatus_ID() == belongingStatus.getKDB_KanbanStatus_ID()) {
				idx = i;
				break;
			}
		}
		if (idx < 0) {
			return null;
		}

		int pct = Math.round(((idx + 1) * 100.0f) / positiveStages.size());
		return Integer.valueOf(Math.max(5, Math.min(100, pct)));
	}

	private static boolean isNegativeTerminalStatus(MKanbanStatus status) {
		if (status == null) {
			return false;
		}
		String val = status.getStatusValue();
		if ("DS".equalsIgnoreCase(val) || "CN".equalsIgnoreCase(val)
				|| "VO".equalsIgnoreCase(val) || "RE".equalsIgnoreCase(val)) {
			return true;
		}
		String name = normalizeStatusName(status);
		return name.contains("perdid") || name.contains("descart")
				|| name.contains("cancel") || name.contains("anulad")
				|| name.contains("lost") || name.contains("reject") || name.contains("void");
	}

	private static boolean isPositiveTerminalStatus(MKanbanStatus status) {
		if (status == null) {
			return false;
		}
		String val = status.getStatusValue();
		if ("CO".equalsIgnoreCase(val) || "CL".equalsIgnoreCase(val) || "CV".equalsIgnoreCase(val)) {
			return true;
		}
		String name = normalizeStatusName(status);
		return name.contains("ganad") || name.contains("convertid")
				|| name.contains("complet") || name.contains("atendid")
				|| name.contains("won") || name.contains("done") || name.contains("finish");
	}

	private static boolean isUtilityStatus(MKanbanStatus status) {
		String name = normalizeStatusName(status);
		return "selected".equals(name);
	}

	private static String normalizeStatusName(MKanbanStatus status) {
		String label = status.getPrintableName();
		if (Util.isEmpty(label)) {
			label = status.getName();
		}
		return label != null ? label.trim().toLowerCase(Locale.ROOT) : "";
	}

	private static int clampPercent(BigDecimal value) {
		if (value == null) {
			return 0;
		}
		int rounded = value.setScale(0, RoundingMode.HALF_UP).intValue();
		return Math.max(0, Math.min(100, rounded));
	}

	/**
	 * Map a completion percentage {@code [0..100]} to its semantic CSS tier class name.
	 *
	 * @param percent percentage value
	 * @return CSS class name ({@code kdb-prog-*})
	 */
	public static String resolveProgressTierClass(int percent) {
		if (percent <= 0) {
			return "kdb-prog-zero";
		}
		if (percent < 40) {
			return "kdb-prog-low";
		}
		if (percent < 70) {
			return "kdb-prog-mid";
		}
		if (percent < 100) {
			return "kdb-prog-high";
		}
		return "kdb-prog-done";
	}

	/**
	 * 	Parse text
	 *	@param text text
	 *	@param po object
	 *	@return parsed text
	 */
	private String parse (String text, PO po, boolean breakLine) {
		if (po == null || text.indexOf('@') == -1)
			return text;

		String inStr = text;
		String token;
		String sql; //devCoffee - 5377
		StringBuilder outStr = new StringBuilder();

		int i = inStr.indexOf('@');
		while (i != -1) {
			outStr.append(inStr.substring(0, i));			// up to @
			inStr = inStr.substring(i+1, inStr.length());	// from first @
			
			//devCoffee - 5377 - Check if is sql
			//Changed () to ENDSQL to support sub queries and be more robust
			if (inStr.startsWith("SQL=")) {
				if (inStr.indexOf("ENDSQL") == -1) {
					log.severe("SQL statement not properly closed");
					return "";
				}
				sql = inStr.substring(4, inStr.indexOf("ENDSQL"));
				String queryValue = getValueFromSanitizedSQL(sql, po);
				outStr.append(queryValue);
				inStr = inStr.substring(inStr.indexOf("ENDSQL") + 6, inStr.length());	// after query
				i = inStr.indexOf('@');
				continue;
			}

			int j = inStr.indexOf('@');						// next @
			if (j < 0) {									// no second tag
				inStr = "@" + inStr;
				break;
			}

			token = inStr.substring(0, j);

			//format string
			String format = "";
			int f = token.indexOf('<');
			if (f > 0 && token.endsWith(">")) {
				format = token.substring(f+1, token.length()-1);
				token = token.substring(0, f);
			}

			outStr.append(parseVariable(token, format, po).toString());		// replace context

			inStr = inStr.substring(j+1, inStr.length());	// from second @
			i = inStr.indexOf('@');

			//if not HTML behave as usual - break line per field
			if (breakLine)
				outStr.append(System.getProperty("line.separator"));
		}

		outStr.append(inStr);				//	add remainder
		return outStr.toString();
	}	//	parse
	
	/**
	 * Sanitizes the SQL query configured in the Kanban Content
	 * it creates a parameterized SQL to avoid SQL injection
	 * @param sqlQuery
	 * @param po
	 * @return a string with the SQL result to be displayed in the Kanban Card
	 */
	private String getValueFromSanitizedSQL(String sqlQuery, PO po) {
		List<Object> params = new ArrayList<>(); 
		String newQuery = sqlQuery;

		if (sqlQuery.indexOf('@') != -1) {
			String inStr = sqlQuery;
			String token;

			int i = inStr.indexOf('@');
			while (i != -1) {
				inStr = inStr.substring(i+1, inStr.length());	// from first @

				int j = inStr.indexOf('@');						// next @
				if (j < 0) {									// no second tag
					inStr = "@" + inStr;
					break;
				}
				token = inStr.substring(0, j);
				newQuery = newQuery.replaceFirst(Pattern.quote("@" + token + "@"), "?");
				params.add(parseVariable(token, null, po));
				
				inStr = inStr.substring(j+1, inStr.length());	// from second @
				i = inStr.indexOf('@');
			}
		}

		return getTextByQuery(newQuery, params);
	}

	/**
	 * 	Parse Variable
	 *	@param variable variable
	 *	@param po po
	 *	@return translated variable or if not found the original tag
	 */
	private Object parseVariable (String variable, String format,PO po) {
		int index = po.get_ColumnIndex(variable);
		if (index == -1) {
			int i = variable.indexOf('.');
			if (i != -1) {
				StringBuilder outStr = new StringBuilder();
				outStr.append(variable.substring(0, i));
				variable = variable.substring(i+1, variable.length());
				outStr.append("_ID"); //Foreign Key column

				index = po.get_ColumnIndex(outStr.toString());

				Integer subRecordId;

				if (index != -1) {
					MColumn column = MColumn.get(Env.getCtx(), po.get_TableName(), po.get_ColumnName(index));
					if (column == null)
						return "";
					MTable table = MTable.get(Env.getCtx(), column.getReferenceTableName());
					if (table == null)
						return "";

					subRecordId = (Integer) po.get_Value(outStr.toString());
					if (subRecordId == null)
						return "";
					PO subPo = table.getPO(subRecordId, null);
					if (subPo == null)
						return "";
					return parseVariable(variable, format, subPo);
				}
			}

			StringBuilder msgreturn = new StringBuilder("@").append(variable).append("@");
			return msgreturn.toString();	//	keep for next
		}	
		//
		MColumn col = MColumn.get(Env.getCtx(), po.get_TableName(), variable);
		Object value = null;
		if (col == null) {
			value = po.get_Value(index);
		} else if (col.isSecure()) {
			value = "********";
		} else if (col.getAD_Reference_ID() == DisplayType.Date || col.getAD_Reference_ID() == DisplayType.DateTime || col.getAD_Reference_ID() == DisplayType.Time) {
			SimpleDateFormat sdf;
			if (format != null && format.length() > 0) {
				sdf = new SimpleDateFormat(format, Env.getLanguage(Env.getCtx()).getLocale());
			} else {
				sdf = DisplayType.getDateFormat(col.getAD_Reference_ID());
			}
			if (po.get_Value(index) != null)
				value = sdf.format (po.get_Value(index));	
		} else if (col.getAD_Reference_ID() == DisplayType.YesNo) {
			if (po.get_ValueAsBoolean(variable))
				value = Msg.getMsg(Env.getCtx(), "Yes");
			else
				value = Msg.getMsg(Env.getCtx(), "No");
		} else if (col.getAD_Reference_ID() == DisplayType.Number || col.getAD_Reference_ID() == DisplayType.Amount) {
			DecimalFormat df;
			if (format != null && format.length() > 0) {
				df =  DisplayType.getNumberFormat(col.getAD_Reference_ID(),null,format);
			} else {
				df = DisplayType.getNumberFormat(col.getAD_Reference_ID());
			}

			if(po.get_Value(index)!=null)
				value = df.format (po.get_Value(index));	
		} else if (col.getAD_Reference_ID() == DisplayType.List) {
			int refID = col.getAD_Reference_Value_ID();
			value = MRefList.getListName(Env.getCtx(), refID, (String) po.get_Value(index));
		} else {
			value = po.get_Value(index);
		}

		if (value == null)
			return "";
		return value;
	}	//	parseVariable
	
	// devCoffee - 5377
	private String getTextByQuery(String sql, List<Object> params) {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			DB.setParameters(ps, params);
			rs = ps.executeQuery();
			String result = null;
			if (rs.next()) {
				switch (rs.getMetaData().getColumnType(1)) {
				case java.sql.Types.BINARY:
					byte[] bytes = rs.getBytes(1);
					result = bytes != null ? Base64.getEncoder().encodeToString(bytes) : "";
					break;

				default:
					result = rs.getString(1);
					break;
				}
				return result != null ? result : "";
			}
		} catch (Exception e) {
			log.log(Level.SEVERE, sql, e);
			return "";
		} finally {
			DB.close(rs, ps);
			ps = null;
			rs = null;
		}

		return "";
	}

	public String getSwimlaneValue() {
		return swimlaneValue;
	}

	public void setSwimlaneValue(String swimlaneValue) {
		this.swimlaneValue = swimlaneValue;
	}
	
	public int getDBPriorityValue() {
		return m_po.get_ValueAsInt(priorityColumnName);
	}
	
	public void savePriorityValue(int priorityValue) {
		m_po.set_ValueOfColumn(priorityColumnName, priorityValue);
		m_po.saveEx();
	}
}
